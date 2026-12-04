
package com.sagark.ecommerce.project.repositories;

import com.sagark.ecommerce.project.model.OrderItem;
import com.sagark.ecommerce.project.model.OrderStatus;
import com.sagark.ecommerce.project.paylod.SalesSummaryDTO;
import com.sagark.ecommerce.project.paylod.SellerFulfillmentStatusDTO;
import com.sagark.ecommerce.project.paylod.SellerTopProductDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    // Calculate total sales for a seller using seller ID.
    @Query("""
        SELECT COALESCE(SUM(oi.orderedProductPrice * oi.quantity), 0)
        FROM OrderItem oi
        WHERE oi.product.user.userId = :sellerId
    """)
    Double getTotalSalesBySellerId(@Param("sellerId") Long sellerId);

    // Count products belonging to a seller.
    long countByProduct_User_UserId(Long sellerId);

    // Dashboard: calculate seller sales, excluding cancelled fulfillment items.
    @Query("""
        SELECT COALESCE(SUM(oi.orderedProductPrice * oi.quantity), 0)
        FROM OrderItem oi
        WHERE LOWER(oi.product.user.email) = LOWER(:email)
        AND oi.fulfillmentStatus <> :cancelledStatus
    """)
    Double getSellerTotalSales(
            @Param("email") String email,
            @Param("cancelledStatus") OrderStatus cancelledStatus
    );

    // Dashboard: count distinct orders containing this seller's products.
    @Query("""
        SELECT COUNT(DISTINCT oi.order.orderId)
        FROM OrderItem oi
        WHERE LOWER(oi.product.user.email) = LOWER(:email)
    """)
    long countSellerOrders(@Param("email") String email);

    // Dashboard: count items waiting for seller processing.
    long countByProduct_User_EmailIgnoreCaseAndFulfillmentStatus(
            String email,
            OrderStatus fulfillmentStatus
    );

    // Dashboard: retrieve the five latest seller order items.
    @EntityGraph(attributePaths = {
            "order",
            "order.address",
            "order.payment",
            "product"
    })
    List<OrderItem> findTop5ByProduct_User_EmailIgnoreCaseOrderByOrder_OrderDateDesc(
            String email
    );

    // Dashboard: daily seller sales from the supplied date onwards.
    @Query("""
        SELECT new com.sagark.ecommerce.project.paylod.SalesSummaryDTO(
            CAST(oi.order.orderDate AS LocalDate),
            SUM(oi.orderedProductPrice * oi.quantity)
        )
        FROM OrderItem oi
        WHERE LOWER(oi.product.user.email) = LOWER(:email)
        AND oi.order.orderDate >= :fromDate
        AND oi.fulfillmentStatus <> :cancelledStatus
        GROUP BY CAST(oi.order.orderDate AS LocalDate)
        ORDER BY CAST(oi.order.orderDate AS LocalDate) ASC
    """)
    List<SalesSummaryDTO> getSellerDailySales(
            @Param("email") String email,
            @Param("fromDate") LocalDateTime fromDate,
            @Param("cancelledStatus") OrderStatus cancelledStatus
    );

    // Paginated order items belonging to the logged-in seller.
    @EntityGraph(attributePaths = {
            "order",
            "order.address",
            "order.payment",
            "product"
    })
    Page<OrderItem> findByProduct_User_EmailIgnoreCase(
            String email,
            Pageable pageable
    );

    // Get only this seller's items from a particular order.
    @EntityGraph(attributePaths = {
            "order",
            "order.address",
            "order.payment",
            "product"
    })
    List<OrderItem> findByOrder_OrderIdAndProduct_User_EmailIgnoreCase(
            Long orderId,
            String email
    );

    // Find an order item only if it belongs to this seller.
    @EntityGraph(attributePaths = {
            "order",
            "order.address",
            "order.payment",
            "product"
    })
    Optional<OrderItem> findByOrderItemIdAndProduct_User_EmailIgnoreCase(
            Long orderItemId,
            String email
    );

    // Count order items for a particular product.
    long countByProduct_ProductId(Long productId);

    // 1. Calculate seller revenue within the selected date range.
    // Cancelled fulfillment items are excluded.
    @Query("""
        SELECT COALESCE(SUM(oi.orderedProductPrice * oi.quantity), 0)
        FROM OrderItem oi
        WHERE LOWER(oi.product.user.email) = LOWER(:email)
        AND oi.order.orderDate >= :fromDate
        AND oi.order.orderDate < :toDateExclusive
        AND oi.fulfillmentStatus <> :cancelledStatus
    """)
    Double getSellerRevenueBetween(
            @Param("email") String email,
            @Param("fromDate") LocalDateTime fromDate,
            @Param("toDateExclusive") LocalDateTime toDateExclusive,
            @Param("cancelledStatus") OrderStatus cancelledStatus
    );

    // 2. Count distinct seller orders within the selected date range.
    @Query("""
        SELECT COUNT(DISTINCT oi.order.orderId)
        FROM OrderItem oi
        WHERE LOWER(oi.product.user.email) = LOWER(:email)
        AND oi.order.orderDate >= :fromDate
        AND oi.order.orderDate < :toDateExclusive
    """)
    Long countSellerOrdersBetween(
            @Param("email") String email,
            @Param("fromDate") LocalDateTime fromDate,
            @Param("toDateExclusive") LocalDateTime toDateExclusive
    );

    // 3. Calculate total units sold by the seller.
    // Cancelled fulfillment items are excluded.
    @Query("""
        SELECT COALESCE(SUM(oi.quantity), 0)
        FROM OrderItem oi
        WHERE LOWER(oi.product.user.email) = LOWER(:email)
        AND oi.order.orderDate >= :fromDate
        AND oi.order.orderDate < :toDateExclusive
        AND oi.fulfillmentStatus <> :cancelledStatus
    """)
    Long getSellerUnitsSoldBetween(
            @Param("email") String email,
            @Param("fromDate") LocalDateTime fromDate,
            @Param("toDateExclusive") LocalDateTime toDateExclusive,
            @Param("cancelledStatus") OrderStatus cancelledStatus
    );

    // 4. Get daily seller revenue for the sales chart.
    @Query("""
        SELECT new com.sagark.ecommerce.project.paylod.SalesSummaryDTO(
            CAST(oi.order.orderDate AS LocalDate),
            SUM(oi.orderedProductPrice * oi.quantity)
        )
        FROM OrderItem oi
        WHERE LOWER(oi.product.user.email) = LOWER(:email)
        AND oi.order.orderDate >= :fromDate
        AND oi.order.orderDate < :toDateExclusive
        AND oi.fulfillmentStatus <> :cancelledStatus
        GROUP BY CAST(oi.order.orderDate AS LocalDate)
        ORDER BY CAST(oi.order.orderDate AS LocalDate) ASC
    """)
    List<SalesSummaryDTO> getSellerSalesBetween(
            @Param("email") String email,
            @Param("fromDate") LocalDateTime fromDate,
            @Param("toDateExclusive") LocalDateTime toDateExclusive,
            @Param("cancelledStatus") OrderStatus cancelledStatus
    );

    // 5. Get seller order-item counts grouped by fulfillment status.
    @Query("""
        SELECT new com.sagark.ecommerce.project.paylod.SellerFulfillmentStatusDTO(
            oi.fulfillmentStatus,
            COUNT(oi)
        )
        FROM OrderItem oi
        WHERE LOWER(oi.product.user.email) = LOWER(:email)
        AND oi.order.orderDate >= :fromDate
        AND oi.order.orderDate < :toDateExclusive
        GROUP BY oi.fulfillmentStatus
        ORDER BY oi.fulfillmentStatus
    """)
    List<SellerFulfillmentStatusDTO> getSellerFulfillmentStatuses(
            @Param("email") String email,
            @Param("fromDate") LocalDateTime fromDate,
            @Param("toDateExclusive") LocalDateTime toDateExclusive
    );

    // 6. Get the top-selling products based on units sold.
    // Cancelled fulfillment items are excluded.
    @Query("""
        SELECT new com.sagark.ecommerce.project.paylod.SellerTopProductDTO(
            oi.product.productId,
            oi.product.productName,
            oi.product.image,
            SUM(oi.quantity),
            SUM(oi.orderedProductPrice * oi.quantity)
        )
        FROM OrderItem oi
        WHERE LOWER(oi.product.user.email) = LOWER(:email)
        AND oi.order.orderDate >= :fromDate
        AND oi.order.orderDate < :toDateExclusive
        AND oi.fulfillmentStatus <> :cancelledStatus
        GROUP BY oi.product.productId, oi.product.productName, oi.product.image
        ORDER BY SUM(oi.quantity) DESC
    """)
    List<SellerTopProductDTO> getSellerTopProducts(
            @Param("email") String email,
            @Param("fromDate") LocalDateTime fromDate,
            @Param("toDateExclusive") LocalDateTime toDateExclusive,
            @Param("cancelledStatus") OrderStatus cancelledStatus,
            Pageable pageable
    );
}
