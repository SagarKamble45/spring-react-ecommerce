
package com.sagark.ecommerce.project.service;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class OrderPricingService {

    private static final BigDecimal FREE_DELIVERY_THRESHOLD =
            new BigDecimal("499.00");

    private static final BigDecimal DELIVERY_CHARGE =
            new BigDecimal("40.00");


    public double calculateDeliveryCharge(Double subtotal) {

        // Empty or invalid cart subtotal should not have a delivery charge.
        if (subtotal == null || subtotal <= 0) {
            return 0.00;
        }

        BigDecimal amount = BigDecimal.valueOf(subtotal)
                .setScale(2, RoundingMode.HALF_UP);

        return amount.compareTo(FREE_DELIVERY_THRESHOLD) >= 0
                ? 0.00
                : DELIVERY_CHARGE.doubleValue();
    }

    public double calculateFinalAmount(Double subtotal) {

        if (subtotal == null || subtotal <= 0) {
            return 0.00;
        }

        BigDecimal amount = BigDecimal.valueOf(subtotal)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal delivery = BigDecimal.valueOf(
                calculateDeliveryCharge(amount.doubleValue())
        );

        return amount.add(delivery)
                .setScale(2, RoundingMode.HALF_UP)
                .doubleValue();
    }

}
