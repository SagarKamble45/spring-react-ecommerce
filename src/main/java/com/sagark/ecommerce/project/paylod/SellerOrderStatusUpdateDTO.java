
package com.sagark.ecommerce.project.paylod;

import com.sagark.ecommerce.project.model.OrderStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class SellerOrderStatusUpdateDTO {

    @NotNull(message = "Fulfillment status is required")
    private OrderStatus status;
}
