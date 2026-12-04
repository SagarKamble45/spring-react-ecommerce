
package com.sagark.ecommerce.project.service;

import com.sagark.ecommerce.project.exceptions.APIException;
import com.sagark.ecommerce.project.exceptions.ResourceNotFoundException;
import com.sagark.ecommerce.project.model.*;
import com.sagark.ecommerce.project.paylod.*;
import com.sagark.ecommerce.project.repositories.OrderItemRepository;
import com.sagark.ecommerce.project.repositories.ProductRepository;
import com.sagark.ecommerce.project.repositories.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class SellerDashboardServiceImpl implements SellerDashboardService {

    private final OrderItemRepository orderItemRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    public SellerDashboardServiceImpl(
            OrderItemRepository orderItemRepository,
            ProductRepository productRepository,
            UserRepository userRepository
    ) {
        this.orderItemRepository = orderItemRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
    }

    // Verify the logged-in user is an active seller.
    private User findActiveSellerOrThrow(String email) {

        User seller = userRepository.findByEmail(email);

        if (seller == null) {
            throw new ResourceNotFoundException("Seller", "email", email);
        }

        boolean isSeller = seller.getRoles().stream()
                .anyMatch(role -> role.getRoleName() == AppRole.ROLE_SELLER);

        if (!isSeller) {
            throw new APIException(
                    "You are not authorized to access the seller dashboard"
            );
        }

        if (seller.getSellerStatus() == SellerStatus.INACTIVE) {
            throw new APIException("Your seller account is inactive");
        }

        return seller;
    }

    // Convert an OrderItem entity into the seller order response DTO.
    private SellerOrderItemDTO mapToSellerOrderItemDTO(OrderItem item) {

        Order order = item.getOrder();
        Product product = item.getProduct();

        SellerOrderItemDTO dto = new SellerOrderItemDTO();

        // Order information.
        dto.setOrderId(order.getOrderId());
        dto.setOrderItemId(item.getOrderItemId());
        dto.setOrderDate(order.getOrderDate());

        // Customer information.
        dto.setCustomerEmail(order.getEmail());

        if (order.getAddress() != null) {

            dto.setCustomerName(order.getAddress().getFullName());

            Address address = order.getAddress();

            dto.setShippingAddress(new AddressDTO(
                    address.getAddressId(),
                    address.getFullName(),
                    address.getPhone(),
                    address.getAddress(),
                    address.getCity(),
                    address.getState(),
                    address.getCountry(),
                    address.getPincode()
            ));

        } else {
            dto.setCustomerName(order.getUserName());
        }

        // Product information.
        dto.setProductId(product.getProductId());
        dto.setProductName(product.getProductName());
        dto.setProductImage(product.getImage());

        // Quantity and pricing.
        dto.setQuantity(item.getQuantity());
        dto.setUnitPrice(item.getOrderedProductPrice());
        dto.setDiscount(item.getDiscount());

        dto.setItemTotal(
                item.getOrderedProductPrice() * item.getQuantity()
        );

        // Seller-specific fulfillment status.
        dto.setFulfillmentStatus(
                item.getFulfillmentStatus() != null
                        ? item.getFulfillmentStatus().name()
                        : OrderStatus.PENDING.name()
        );

        // Payment information.
        if (order.getPayment() != null) {

            dto.setPaymentMethod(
                    order.getPayment().getPaymentMethod()
            );

            dto.setPaymentStatus(
                    order.getPayment().getPgStatus()
            );
        }

        return dto;
    }

    @Override
    public SellerDashboardResponse getSellerDashboard(String email) {

        // Verify seller account.
        findActiveSellerOrThrow(email);

        // Calculate total sales, excluding cancelled fulfillment items.
        Double totalSales = orderItemRepository.getSellerTotalSales(
                email,
                OrderStatus.CANCELLED
        );

        // Count distinct customer orders containing seller products.
        long totalOrders = orderItemRepository.countSellerOrders(email);

        // Count all products belonging to the seller.
        long totalProducts =
                productRepository.countByUser_EmailIgnoreCase(email);

        // Count order items waiting for seller processing.
        long pendingFulfillment =
                orderItemRepository
                        .countByProduct_User_EmailIgnoreCaseAndFulfillmentStatus(
                                email,
                                OrderStatus.PENDING
                        );

        // Count products with low stock (1-5 units).
        long lowStockProducts =
                productRepository.countSellerLowStockProducts(email);

        // Count products that are out of stock.
        long outOfStockProducts =
                productRepository.countSellerOutOfStockProducts(email);

        // Retrieve the latest five seller order items.
        List<SellerOrderItemDTO> recentOrders =
                orderItemRepository
                        .findTop5ByProduct_User_EmailIgnoreCaseOrderByOrder_OrderDateDesc(
                                email
                        )
                        .stream()
                        .map(this::mapToSellerOrderItemDTO)
                        .toList();

        // Retrieve daily sales for the last 30 days.
        LocalDate fromDate = LocalDate.now().minusDays(29);
        LocalDateTime fromDateTime = fromDate.atStartOfDay();

        List<SalesSummaryDTO> salesOverview =
                orderItemRepository.getSellerDailySales(
                        email,
                        fromDateTime,
                        OrderStatus.CANCELLED
                );

        // Combine all dashboard data into one response.
        return new SellerDashboardResponse(
                totalSales != null ? totalSales : 0.0,
                totalOrders,
                totalProducts,
                pendingFulfillment,
                lowStockProducts,
                outOfStockProducts,
                recentOrders,
                salesOverview
        );
    }

    @Override
    public SellerAnalyticsResponse getSellerAnalytics(
            String email,
            LocalDate fromDate,
            LocalDate toDate
    ) {
        System.out.println(fromDate);
        System.out.println(toDate);
        // Validate that both dates are provided.
        if (fromDate == null || toDate == null) {
            throw new APIException("From date and to date are required");
        }

        // Prevent unnecessarily large analytics queries.
        if (fromDate.plusDays(364).isBefore(toDate)) {
            throw new APIException(
                    "Analytics date range cannot exceed 365 days"
            );
        }

        // Validate that the start date is not after the end date.
        if (fromDate.isAfter(toDate)) {
            throw new APIException("From date cannot be after to date");
        }

        // Get today's date using the application's India timezone.
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Kolkata"));

        // Analytics cannot be generated for future dates.
        if (fromDate.isAfter(today) || toDate.isAfter(today)) {
            throw new APIException("Analytics dates cannot be in the future");
        }

        // Verify that the logged-in user is an active seller.
        findActiveSellerOrThrow(email);


        // Convert date-only values into a consistent date-time range.
        LocalDateTime fromDateTime = fromDate.atStartOfDay();

        LocalDateTime toDateExclusive = toDate
                .plusDays(1)
                .atStartOfDay();


        // 1. Calculate total revenue within the selected date range.
        Double totalRevenue = orderItemRepository.getSellerRevenueBetween(
                email,
                fromDateTime,
                toDateExclusive,
                OrderStatus.CANCELLED
        );

        if (totalRevenue == null) {
            totalRevenue = 0.0;
        }

        // 2. Count distinct customer orders within the date range.
        Long totalOrders = orderItemRepository.countSellerOrdersBetween(
                email,
                fromDateTime,
                toDateExclusive
        );

        if (totalOrders == null) {
            totalOrders = 0L;
        }

        // 3. Calculate average order value.
        // Avoid division by zero when there are no orders.
        Double averageOrderValue = totalOrders > 0
                ? totalRevenue / totalOrders
                : 0.0;

        // 4. Calculate total units sold.
        Long unitsSold = orderItemRepository.getSellerUnitsSoldBetween(
                email,
                fromDateTime,
                toDateExclusive,
                OrderStatus.CANCELLED
        );

        if (unitsSold == null) {
            unitsSold = 0L;
        }

        // 5. Create the analytics summary.
        SellerAnalyticsSummaryDTO summary =
                new SellerAnalyticsSummaryDTO(
                        totalRevenue,
                        totalOrders,
                        averageOrderValue,
                        unitsSold
                );

        // 6. Retrieve daily revenue for the sales chart.
        List<SalesSummaryDTO> salesOverview =
                orderItemRepository.getSellerSalesBetween(
                        email,
                        fromDateTime,
                        toDateExclusive,
                        OrderStatus.CANCELLED
                );

        // 7. Retrieve fulfillment status distribution.
        List<SellerFulfillmentStatusDTO> fulfillmentStatuses =
                orderItemRepository.getSellerFulfillmentStatuses(
                        email,
                        fromDateTime,
                        toDateExclusive
                );

        // 8. Retrieve the top 10 selling products.
        List<SellerTopProductDTO> topProducts =
                orderItemRepository.getSellerTopProducts(
                        email,
                        fromDateTime,
                        toDateExclusive,
                        OrderStatus.CANCELLED,
                        PageRequest.of(0, 10)
                );

        // 9. Combine all analytics information into one response.
        return new SellerAnalyticsResponse(
                fromDate,
                toDate,
                summary,
                salesOverview,
                fulfillmentStatuses,
                topProducts
        );
    }
}
