package com.sagark.ecommerce.project.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum OrderStatus {

    ORDER_ACCEPTED("Order Accepted !"),
    PENDING("Pending"),
    PROCESSING("Processing"),
    SHIPPED("Shipped"),
    DELIVERED("Delivered"),
    CANCELLED("Cancelled");

    private final String label;

    OrderStatus(String label){
        this.label=label;
    }

    // Keep the existing frontend response labels
    @JsonValue
    public String getLabel(){
        return label;
    }

    // Accept existing frontend values such as "Processing"
    @JsonCreator
    public static OrderStatus fromValue(String value){
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Order status cannot be empty");
        }
        for (OrderStatus status : values()) {
            if (status.name().equalsIgnoreCase(value.trim())
                    || status.label.equalsIgnoreCase(value.trim())) {
                return status;
            }
        }

        throw new IllegalArgumentException(
                "Invalid order status: " + value
        );
    }

    @Override
    public String toString() {
        return label;
    }
}
