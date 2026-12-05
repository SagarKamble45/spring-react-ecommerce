package com.sagark.ecommerce.project.service;

import com.sagark.ecommerce.project.exceptions.APIException;
import com.sagark.ecommerce.project.exceptions.ResourceNotFoundException;
import com.sagark.ecommerce.project.model.*;
import com.sagark.ecommerce.project.paylod.*;

import com.sagark.ecommerce.project.repositories.*;
import jakarta.transaction.Transactional;
import org.antlr.v4.runtime.atn.SemanticContext;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.util.AutoPopulatingList;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;

@Service
public class OrderServiceImpl implements OrderService {
    @Autowired
    CartRepository cartRepository;

    @Autowired
    AddressRepository addressRepository;

    @Autowired
    PaymentRepository paymentRepository;

    @Autowired
    OrderRepository orderRepository;

    @Autowired
    OrderItemRepository orderItemRespository;

    @Autowired
    ProductRepository productRepository;

    @Autowired
    CartService cartService;

    @Autowired
    ModelMapper modelMapper;

    @Autowired
    private CartItemRepository cartItemRepository;

    @Autowired
    OrderPricingService orderPricingService;


    @Override
    @Transactional
    public OrderDTO placeOrder(
            String emailId,
            String username,
            Long addressId,
            String paymentMethod,
            String pgName,
            String pgPaymentId,
            String pgStatus,
            String pgResponseMessage
    ) {

        // validate verified payment details
        if (pgName == null || pgName.isBlank()
                || pgPaymentId == null || pgPaymentId.isBlank()){
            throw new APIException("Verified payment details are missing");
        }

        // Prevent reuse of an already processed payement
        if (paymentRepository.existsByPgNameAndPgPaymentId(
                pgName,
                pgPaymentId
        )){
            throw new APIException("This payment has already been used for another order");
        }

        // Getting User cart
        Cart userCart = cartRepository.findCartByEmail(emailId);

        if (userCart == null || userCart.getCartItems().isEmpty()) {
            throw new ResourceNotFoundException("Cart", "email", emailId);
        }

        // Fetch the selected address and verify ownership.
        Address address = addressRepository
                .findByAddressIdAndUser_Email(addressId, emailId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Address", "addressId", addressId
                        )
                );

        // Create a stable snapshot for the cart items.
        List<CartItem> cartItems = new ArrayList<>(userCart.getCartItems());

        // Lock products in a consistent order to reduce deadlock risk.
        cartItems.sort(
                Comparator.comparing(
                        item -> item.getProduct().getProductId()
                )
        );

        List<OrderItem> orderItems = new ArrayList<>();

        double orderTotal = 0.0;

        // Store already locked products for reuse during stock deduction.
        Map<Long, Product> lockedProducts = new LinkedHashMap<>();

        // Lock and validate every product before making any stock changes.
        for (CartItem cartItem : cartItems) {

            Long productId = cartItem.getProduct().getProductId();
            Integer requestedQuantity = cartItem.getQuantity();

            if (requestedQuantity == null || requestedQuantity <= 0) {
                throw new APIException("Invalid product quantity in cart");
            }

            // Lock the product row.
            Product product = productRepository.findByIdForUpdate(productId)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Product", "productId", productId
                    ));

            // Store the locked product so we don't need to lock it again.
            lockedProducts.put(productId, product);

            // Check available inventory.
            if (product.getQuantity() == null
                    || product.getQuantity() < requestedQuantity) {
                throw new APIException(
                        "Insufficient stock for " + product.getProductName()
                );
            }

            // Validate the cart's stored price.
            if (cartItem.getProductPrice() == null
                    || cartItem.getProductPrice() < 0) {
                throw new APIException(
                        "Invalid product price for " + product.getProductName()
                );
            }

            // Calculate the order total using the server-stored cart price.
            double itemTotal = cartItem.getProductPrice() * requestedQuantity;

            orderTotal += itemTotal;

            // Prepare the order item.
            OrderItem orderItem = new OrderItem();

            orderItem.setProduct(product);
            orderItem.setQuantity(requestedQuantity);
            orderItem.setDiscount(
                    cartItem.getDiscount() == null ? 0.0 : cartItem.getDiscount()
            );
            orderItem.setOrderedProductPrice(cartItem.getProductPrice());
            orderItem.setFulfillmentStatus(OrderStatus.PENDING);

            orderItems.add(orderItem);
        }

        // Create the order.
        Order order = new Order();

        order.setUserName(username);
        order.setEmail(emailId);
        order.setOrderDate(
                LocalDateTime.now(ZoneId.of("Asia/Kolkata"))
        );
        order.setSubtotal(orderTotal);
        order.setDeliveryCharge(
                orderPricingService.calculateDeliveryCharge(orderTotal)
        );
        order.setTotalAmount(
                orderPricingService.calculateFinalAmount(orderTotal)
        );
        order.setOrderStatus(OrderStatus.ORDER_ACCEPTED);
        order.setAddress(address);

        // Save payment information.
        Payment payment = new Payment(
                paymentMethod,
                pgPaymentId,
                pgStatus,
                pgResponseMessage,
                pgName
        );

        try {
            paymentRepository.saveAndFlush(payment);
        } catch (DataIntegrityViolationException e) {
            throw new APIException(
                    "This payment has already been used for another order"
            );
        }

        order.setPayment(payment);

        // Save the order.
        Order savedOrder = orderRepository.save(order);


        // Associate and save all order items.
        for (OrderItem orderItem : orderItems) {
            orderItem.setOrder(savedOrder);
        }

        List<OrderItem> savedOrderItems = orderItemRespository.saveAll(orderItems);

        // Deduct stock using the already locked products.
        for (CartItem cartItem : cartItems) {

            Long productId = cartItem.getProduct().getProductId();

            Product product = lockedProducts.get(productId);

            product.setQuantity(
                    product.getQuantity() - cartItem.getQuantity()
            );

            productRepository.save(product);
        }

        // Clear the cart only after successful order processing.
        cartItemRepository.deleteAllByCartId(userCart.getCartId());

        userCart.setTotalPrice(0.0);
        cartRepository.save(userCart);

        // Return the order summary.
        OrderDTO orderDTO = modelMapper.map(savedOrder, OrderDTO.class);

        savedOrderItems.forEach(
                item -> orderDTO.getOrderItems().add(
                        modelMapper.map(item, OrderItemDTO.class)
                )
        );

        orderDTO.setAddressId(addressId);

        return orderDTO;
    }


    @Override
    public OrderResponse getAllOrders(Integer pageNumber, Integer pageSize, String sortBy, String sortOrder) {

        Sort sortByAndOrder = sortOrder.equalsIgnoreCase("asc") ?
                Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();

        Pageable pageDetails = PageRequest.of(pageNumber, pageSize, sortByAndOrder);
        Page<Order> pageOrders = orderRepository.findAll(pageDetails);
        List<Order> orders = pageOrders.getContent();

        List<OrderDTO> orderDTOs = orders.stream().map(order->modelMapper.map(order, OrderDTO.class)).toList();

        OrderResponse orderResponse = new OrderResponse();

        orderResponse.setContent(orderDTOs);
        orderResponse.setPageNumber(pageOrders.getNumber());
        orderResponse.setPageSize(pageOrders.getSize());
        orderResponse.setTotalPages(pageOrders.getTotalPages());
        orderResponse.setTotalElements(pageOrders.getTotalElements());

        return orderResponse;
    }

    @Override
    public List<SalesSummaryDTO> getSalesSummary() {
        return orderRepository.findDailySalesSummary();
    }

    @Override
    public OrderDTO updateOrder(Long orderId, OrderStatus status) {

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Order",
                                "orderId",
                                orderId
                        )
                );

        // Update the overall customer order status.
        order.setOrderStatus(status);

        Order updatedOrder = orderRepository.save(order);

        return modelMapper.map(updatedOrder, OrderDTO.class);
    }

    @Override
    public OrderStatsDTO getOrderStats() {

        OrderStatsDTO orderStatsDTO = new OrderStatsDTO();
        long orderCount = orderRepository.count();
        Double totalRevenue = orderRepository.getTotalRevenue();

        long totalDeliverdOrders = orderRepository.getTotalDeliverdOrders();
        long totalProcessedOrders = orderRepository.getTotalProcessedOrders();
        long totalPendingOrders = orderRepository.getTotalPendingOrders();
        long totalCancelledOrders = orderRepository.getTotalCancelledOrders();
        long totalShippedOrders = orderRepository.getTotalShippedOrders();

        orderStatsDTO.setTotalOrders(String.valueOf(orderCount));
        orderStatsDTO.setTotalRevenue(String.valueOf(totalRevenue));
        orderStatsDTO.setTotalDelivered(String.valueOf(totalDeliverdOrders));
        orderStatsDTO.setTotalProcessed(String.valueOf(totalProcessedOrders));
        orderStatsDTO.setPendingOrders(String.valueOf(totalPendingOrders));
        orderStatsDTO.setCancelledOrders(String.valueOf(totalCancelledOrders));
        orderStatsDTO.setShippedOrders(String.valueOf(totalShippedOrders));

        return orderStatsDTO;
    }

    @Override
    public List<RecentOrderDTO> getLatestFiveOrders() {
        List<Order> orders = orderRepository.findLatestFiveOrders();

        List<RecentOrderDTO> result = orders.stream()
                .map(order -> modelMapper.map(order, RecentOrderDTO.class))
                .toList();

        return result;
    }

    @Override
    @Transactional
    public OrderResponse getMyOrders(
            String email,
            Integer pageNumber,
            Integer pageSize,
            String sortBy,
            String sortOrder,
            String status,
            LocalDate fromDate,
            LocalDate toDate
    ) {

        // Validate pagination values before creating the PageRequest
        if (pageNumber == null || pageNumber < 0){
            throw new APIException("Page number cannot be negative");
        }

        if (pageSize == null || pageSize <=0 ){
            throw new APIException("Page size must be greater than zero");
        }



        // Validate date range
        if (fromDate != null && toDate != null
                && fromDate.isAfter(toDate)){
            throw new APIException("From date cannot be after to date");
        }

        // Normalise and validate the selected status
        String normalizedStatus = (status == null || status.isBlank())
                ? "ALL" : status.trim().toUpperCase();

        List<String> allowedStatuses = List.of(
                "ALL",
                "IN_PROGRESS",
                "DELIVERED",
                "CANCELLED"
        );

        if (!allowedStatuses.contains(normalizedStatus)) {
            throw new APIException("Invalid order status filter");
        }

        // Validating sorting field
        if (sortBy == null || sortBy.isBlank()){
            sortBy="orderDate";
        }

        if (sortOrder != null
                && !List.of("asc", "desc").contains(sortOrder.toLowerCase())) {
            throw new APIException("Invalid sorting order");
        }

        if (!List.of("orderDate", "orderId", "totalAmount", "orderStatus")
                .contains(sortBy)) {
            throw new APIException("Invalid order sorting field");
        }

        // Apply ascending or descending sorting
        Sort sortByAndOrder = "asc".equalsIgnoreCase(sortOrder)
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();

        // Create pagination details
        Pageable pageDetails = PageRequest.of(
                pageNumber,
                pageSize,
                sortByAndOrder
        );


        // Always provide non-null date boundaries for PostgreSQL.
        LocalDateTime fromDateTime = fromDate != null
                ? fromDate.atStartOfDay()
                : LocalDateTime.of(1900, 1, 1, 0, 0);

        LocalDateTime toDateExclusive = toDate != null
                ? toDate.plusDays(1).atStartOfDay()
                : LocalDateTime.of(9999, 12, 31, 23, 59, 59);

        // Fetch orders using all selected filters
        Page<Order> pageOrders = orderRepository.findMyOrdersWithFilters(
                email,
                normalizedStatus,
                fromDateTime,
                toDateExclusive,
                pageDetails
        );

        // Convert each Order entity into the customer-facing response
        List<OrderDTO> orderDTOS = pageOrders.getContent()
                .stream()
                .map(order -> {

                    // Map the main order details
                    OrderDTO orderDTO =
                            modelMapper.map(order, OrderDTO.class);

                    // Calculate the status using seller fulfillment statuses
                    orderDTO.setCustomerOrderStatus(
                                    getCustomerOrderStatus(order)
                    );

                    // Include the delivery address in the customer order response.
                    if (order.getAddress() != null) {
                        orderDTO.setShippingAddress(
                                modelMapper.map(order.getAddress(), AddressDTO.class)
                        );
                    }

                    // Map evry order itm with its individual fulfillment status
                    List<OrderItemDTO> itemDTOS = order.getOrderItems()
                            .stream()
                            .map(this::mapToCustomerOrderItemDTO)
                            .toList();

                    orderDTO.setOrderItems(itemDTOS);

                    return orderDTO;
                }).toList();

        // Prepare the paginated response
        OrderResponse orderResponse = new OrderResponse();

        orderResponse.setContent(orderDTOS);
        orderResponse.setPageNumber(pageOrders.getNumber());
        orderResponse.setPageSize(pageOrders.getSize());
        orderResponse.setTotalPages(pageOrders.getTotalPages());
        orderResponse.setTotalElements(pageOrders.getTotalElements());
        orderResponse.setLastPage(pageOrders.isLast());

        return orderResponse;
    }

    /**
     * Derive the customer-facing order status from the fulfillment
     * status of all items belonging to the order.
     */
    private String getCustomerOrderStatus(Order order) {

        // An admin cancellation takes priority over item statuses.
        if (order.getOrderStatus() == OrderStatus.CANCELLED) {
            return "Cancelled";
        }

        List<OrderItem> items = order.getOrderItems();

        // Fallback for older orders that might not have order items.
        if (items == null || items.isEmpty()) {
            return order.getOrderStatus() != null
                    ? order.getOrderStatus().getLabel()
                    : "Pending";
        }

        // Treat a missing fulfillment status as PENDING.
        List<OrderStatus> statuses = items.stream()
                .map(item -> item.getFulfillmentStatus() == null
                        ? OrderStatus.PENDING
                        : item.getFulfillmentStatus())
                .toList();

        boolean allCancelled = statuses.stream()
                .allMatch(status -> status == OrderStatus.CANCELLED);

        boolean anyCancelled = statuses.stream()
                .anyMatch(status -> status == OrderStatus.CANCELLED);

        boolean allDelivered = statuses.stream()
                .allMatch(status -> status == OrderStatus.DELIVERED);

        boolean anyDelivered = statuses.stream()
                .anyMatch(status -> status == OrderStatus.DELIVERED);

        boolean allShipped = statuses.stream()
                .allMatch(status -> status == OrderStatus.SHIPPED);

        boolean allPending = statuses.stream()
                .allMatch(status -> status == OrderStatus.PENDING);

        if (allCancelled) {
            return "Cancelled";
        }

        if (anyCancelled) {
            return "Partially Cancelled";
        }

        if (allDelivered) {
            return "Delivered";
        }

        if (anyDelivered) {
            return "Partially Delivered";
        }

        if (allShipped) {
            return "Shipped";
        }

        if (allPending) {
            return "Pending";
        }

        return "In Progress";
    }

    /**
     * Convert an OrderItem entity into the customer-facing DTO,
     * including its individual fulfillment status.
     */
    private OrderItemDTO mapToCustomerOrderItemDTO(OrderItem item) {

        OrderItemDTO itemDTO = modelMapper.map(item, OrderItemDTO.class);

        itemDTO.setFulfillmentStatus(
                item.getFulfillmentStatus() == null
                        ? OrderStatus.PENDING.getLabel()
                        : item.getFulfillmentStatus().getLabel()
        );

        return itemDTO;
    }
}