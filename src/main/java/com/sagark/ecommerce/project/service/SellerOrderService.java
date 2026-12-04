
package com.sagark.ecommerce.project.service;

import com.sagark.ecommerce.project.model.OrderStatus;
import com.sagark.ecommerce.project.paylod.SellerOrderItemDTO;
import com.sagark.ecommerce.project.paylod.SellerOrderResponse;

import java.util.List;

public interface SellerOrderService {

    SellerOrderResponse getSellerOrders(
            String email,
            Integer pageNumber,
            Integer pageSize,
            String sortBy,
            String sortOrder
    );

    List<SellerOrderItemDTO> getSellerOrderById(
            String email,
            Long orderId
    );

    SellerOrderItemDTO updateOrderItemStatus(
            String email,
            Long orderItemId,
            OrderStatus status
    );
}
