
package com.sagark.ecommerce.project.service;

import com.sagark.ecommerce.project.exceptions.APIException;
import com.sagark.ecommerce.project.exceptions.ResourceNotFoundException;
import com.sagark.ecommerce.project.model.*;
import com.sagark.ecommerce.project.paylod.*;
import com.sagark.ecommerce.project.repositories.OrderItemRepository;
import com.sagark.ecommerce.project.repositories.UserRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class SellerOrderServiceImpl implements SellerOrderService {

    private final OrderItemRepository orderItemRespository;
    private final UserRepository userRepository;

    public SellerOrderServiceImpl(
            OrderItemRepository orderItemRespository,
            UserRepository userRepository
    ) {
        this.orderItemRespository = orderItemRespository;
        this.userRepository = userRepository;
    }

    // Verify that the logged-in user is a seller.
    // An inactive seller cannot manage orders.
    private User findSellerOrThrow(String email) {

        User seller = userRepository.findByEmail(email);

        if (seller == null) {
            throw new ResourceNotFoundException(
                    "Seller", "email", email
            );
        }

        boolean isSeller = seller.getRoles()
                .stream()
                .anyMatch(role -> role.getRoleName() == AppRole.ROLE_SELLER);

        if (!isSeller) {
            throw new APIException("You are not authorized to access seller orders");
        }

        if (seller.getSellerStatus() == SellerStatus.INACTIVE) {
            throw new APIException("Your seller account is inactive");
        }

        return seller;
    }

    // Validate pagination and sorting values.
    private Pageable createPageable(
            Integer pageNumber,
            Integer pageSize,
            String sortBy,
            String sortOrder
    ) {

        if (pageNumber == null || pageNumber < 0) {
            throw new APIException("Page number cannot be negative");
        }

        if (pageSize == null || pageSize <= 0 || pageSize > 100) {
            throw new APIException("Page size must be between 1 and 100");
        }

        // Only allow fields that belong to OrderItem.
        List<String> allowedSortFields = List.of(
                "orderItemId",
                "quantity",
                "orderedProductPrice",
                "discount",
                "fulfillmentStatus"
        );

        if (sortBy == null || !allowedSortFields.contains(sortBy)) {
            sortBy = "orderItemId";
        }

        Sort sort = "desc".equalsIgnoreCase(sortOrder)
                ? Sort.by(sortBy).descending()
                : Sort.by(sortBy).ascending();

        return PageRequest.of(pageNumber, pageSize, sort);
    }

    // Convert an OrderItem entity into the seller's order-item DTO.
    private SellerOrderItemDTO mapToSellerOrderItemDTO(OrderItem item) {

        Order order = item.getOrder();
        Product product = item.getProduct();

        SellerOrderItemDTO dto = new SellerOrderItemDTO();

        // Order information
        dto.setOrderId(order.getOrderId());
        dto.setOrderItemId(item.getOrderItemId());
        dto.setOrderDate(order.getOrderDate());

        // Customer information
        dto.setCustomerEmail(order.getEmail());

        if (order.getAddress() != null) {
            dto.setCustomerName(order.getAddress().getFullName());
            dto.setShippingAddress(
                    mapAddressToDTO(order.getAddress())
            );
        } else {
            dto.setCustomerName(order.getUserName());
        }

        // Product information
        dto.setProductId(product.getProductId());
        dto.setProductName(product.getProductName());
        dto.setProductImage(product.getImage());

        // Quantity and pricing
        dto.setQuantity(item.getQuantity());
        dto.setUnitPrice(item.getOrderedProductPrice());
        dto.setDiscount(item.getDiscount());

        double itemTotal =
                item.getOrderedProductPrice() * item.getQuantity();

        dto.setItemTotal(itemTotal);

        // Seller-specific fulfillment status
        dto.setFulfillmentStatus(
                item.getFulfillmentStatus() != null
                        ? item.getFulfillmentStatus().name()
                        : OrderStatus.PENDING.name()
        );

        // Payment information
        if (order.getPayment() != null) {
            dto.setPaymentMethod(order.getPayment().getPaymentMethod());
            dto.setPaymentStatus(order.getPayment().getPgStatus());
            dto.setPaymentId(order.getPayment().getPgPaymentId());
        }

        return dto;
    }

    // Convert Address entity into AddressDTO.
    private AddressDTO mapAddressToDTO(Address address) {

        return new AddressDTO(
                address.getAddressId(),
                address.getFullName(),
                address.getPhone(),
                address.getAddress(),
                address.getCity(),
                address.getState(),
                address.getCountry(),
                address.getPincode()
        );
    }

    // 1. Get paginated order items belonging to the seller.
    @Override
    @Transactional(readOnly = true)
    public SellerOrderResponse getSellerOrders(
            String email,
            Integer pageNumber,
            Integer pageSize,
            String sortBy,
            String sortOrder
    ) {

        findSellerOrThrow(email);

        Pageable pageable = createPageable(
                pageNumber,
                pageSize,
                sortBy,
                sortOrder
        );

        Page<OrderItem> orderItemPage =
                orderItemRespository.findByProduct_User_EmailIgnoreCase(
                        email,
                        pageable
                );

        List<SellerOrderItemDTO> content =
                orderItemPage.getContent()
                        .stream()
                        .map(this::mapToSellerOrderItemDTO)
                        .toList();

        return new SellerOrderResponse(
                content,
                orderItemPage.getNumber(),
                orderItemPage.getSize(),
                orderItemPage.getTotalElements(),
                orderItemPage.getTotalPages(),
                orderItemPage.isLast()
        );
    }

    // 2. Get only the seller's products from a particular customer order.
    @Override
    @Transactional(readOnly = true)
    public List<SellerOrderItemDTO> getSellerOrderById(
            String email,
            Long orderId
    ) {

        findSellerOrThrow(email);

        List<OrderItem> orderItems =
                orderItemRespository
                        .findByOrder_OrderIdAndProduct_User_EmailIgnoreCase(
                                orderId,
                                email
                        );

        if (orderItems.isEmpty()) {
            throw new ResourceNotFoundException(
                    "Seller order items", "orderId", orderId
            );
        }

        return orderItems.stream()
                .map(this::mapToSellerOrderItemDTO)
                .toList();
    }

    // 3. Update fulfillment status of one seller-owned order item.
    @Override
    public SellerOrderItemDTO updateOrderItemStatus(
            String email,
            Long orderItemId,
            OrderStatus status
    ) {

        findSellerOrThrow(email);

        if (status == null) {
            throw new APIException("Fulfillment status is required");
        }

        // This query also verifies that the item belongs to this seller.
        OrderItem orderItem =
                orderItemRespository
                        .findByOrderItemIdAndProduct_User_EmailIgnoreCase(
                                orderItemId,
                                email
                        )
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Order item",
                                        "orderItemId",
                                        orderItemId
                                )
                        );

        // Validate whether the seller can perform this status transition
        validateSellerStatusTransition(
                orderItem.getFulfillmentStatus(),
                status
        );

        // Update only the seller-specific fulfillment status
        orderItem.setFulfillmentStatus(status);

        OrderItem updatedItem = orderItemRespository.save(orderItem);


        return mapToSellerOrderItemDTO(updatedItem);
    }

    private void validateSellerStatusTransition(
            OrderStatus currentStatus,
            OrderStatus newStatus
    ){

        if (currentStatus == null){
            throw new APIException("Current fulfillment status is missing");
        }

        if (newStatus == null){
            throw new APIException("New fulfillment status is required");
        }

        // Allow repeated requests without changing anything
        if (currentStatus == newStatus){
            return;

        }

        boolean validTransition = switch (currentStatus){
            case PENDING -> newStatus == OrderStatus.PROCESSING;

            case PROCESSING -> newStatus == OrderStatus.SHIPPED;

            case SHIPPED -> newStatus == OrderStatus.DELIVERED;

            // No further seller transitions are allowed
            case DELIVERED, CANCELLED, ORDER_ACCEPTED -> false;
        };

        if (!validTransition){
            throw new APIException(
                    "Invalid fulfillment status transition: "
                            + currentStatus + " -> " + newStatus);
        };
    }
}
