package com.sagark.ecommerce.project.paylod;

import com.sagark.ecommerce.project.model.OrderStatus;

public record SellerFulfillmentStatusDTO (
        OrderStatus status,
        Long itemCount
) {

}
