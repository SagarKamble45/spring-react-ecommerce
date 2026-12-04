package com.sagark.ecommerce.project.paylod;

public record SellerTopProductDTO(
        Long productId,
        String productName,
        String productImage,
        Long unitsSold,
        Double revenue
) {
}
