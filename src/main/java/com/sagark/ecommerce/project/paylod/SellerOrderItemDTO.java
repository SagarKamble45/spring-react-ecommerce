package com.sagark.ecommerce.project.paylod;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SellerOrderItemDTO {

    // Order information
    private Long orderId;
    private Long orderItemId;
    private LocalDateTime orderDate;

    // Customer information
    private String customerName;
    private String customerEmail;
    private AddressDTO shippingAddress;

    // Product information
    private Long productId;
    private String productName;
    private String productImage;

    // Purchased quantity and pricing
    private Integer quantity;
    private double unitPrice;
    private double discount;
    private double itemTotal;

    // Seller-specific fulfillment status
    private String fulfillmentStatus;

    // Payment information
    private String paymentMethod;
    private String paymentStatus;
    private String paymentId;

}
