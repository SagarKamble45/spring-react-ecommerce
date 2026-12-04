
package com.sagark.ecommerce.project.paylod;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderDTO {

    private Long orderId;
    private String email;
    private List<OrderItemDTO> orderItems;
    private LocalDateTime orderDate;
    private PaymentDTO payment;
    private Double totalAmount;

    // Existing overall order status, retained for admin compatibility.
    private String orderStatus;

    // Derived status displayed to the customer.
    private String customerOrderStatus;

    private Long addressId;
    private AddressDTO shippingAddress;
    private String userName;
}
