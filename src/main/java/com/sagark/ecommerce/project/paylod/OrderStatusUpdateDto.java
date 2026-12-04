package com.sagark.ecommerce.project.paylod;

import com.sagark.ecommerce.project.model.OrderStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
public class OrderStatusUpdateDto {
    private OrderStatus status;
}
