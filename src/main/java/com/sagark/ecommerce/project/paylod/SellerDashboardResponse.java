package com.sagark.ecommerce.project.paylod;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SellerDashboardResponse {

    // seller overview
    private double totalSales;
    private long totalOrders;
    private long totalProducts;

    // Prdouct fulfillment and stock statistics
    private long pendingFulfillment;
    private long lowStockProducts;
    private long outOfStockProducts;

    // Dashboard widgets
    private List<SellerOrderItemDTO> recentOrders;
    private List<SalesSummaryDTO> salesOverview;

}
