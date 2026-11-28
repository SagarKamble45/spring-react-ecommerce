
package com.sagark.ecommerce.project.repositories;

import com.sagark.ecommerce.project.model.OrderItem;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OrderItemRespository extends JpaRepository<OrderItem, Long> {

    // Existing method: calculate total sales for a seller.
    @Query("""
        SELECT COALESCE(SUM(oi.orderedProductPrice * oi.quantity), 0)
        FROM OrderItem oi
        WHERE oi.product.user.userId = :sellerId
    """)
    Double getTotalSalesBySellerId(@Param("sellerId") Long sellerId);

    // Existing method: count products belonging to a seller.
    long countByProduct_User_UserId(Long sellerId);

    // 1. Get paginated order items belonging to the logged-in seller.
    // Related order, address, payment and product are loaded together.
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

    // 2. Get only this seller's items from a particular order.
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

    // 3. Find one order item only if it belongs to this seller.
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


    long countByProduct_ProductId(Long productId);
}
