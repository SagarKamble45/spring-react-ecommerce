package com.sagark.ecommerce.project.paylod;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CartDTO {

    private Long cartId;

    // Product subtotal, excluding delivery charges.
    private Double totalPrice;

    // Delivery charge based on the subtotal.
    private Double deliveryCharge;

    // Final payable amount: subtotal + delivery charge.
    private Double finalAmount;

    private List<ProductDTO> products = new ArrayList<>();
}
