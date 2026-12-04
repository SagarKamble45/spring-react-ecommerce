package com.sagark.ecommerce.project.paylod;

public record SellerAnalyticsSummaryDTO (
    Double totalRevenue,
    Long totalOrders,
    Double averageOrderValue,
    Long unitsSold
){

}
