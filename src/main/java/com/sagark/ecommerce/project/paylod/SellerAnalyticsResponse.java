
package com.sagark.ecommerce.project.paylod;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class SellerAnalyticsResponse {

    // Selected analytics date range
    private LocalDate fromDate;
    private LocalDate toDate;

    // Main analytics KPI summary
    private SellerAnalyticsSummaryDTO summaryDTO;

    // Daily revenue chart data
    private List<SalesSummaryDTO> salesOverview;

    // Order fulfillment status distribution
    private List<SellerFulfillmentStatusDTO> fulfillmentStatuses;

    // Top-selling products
    private List<SellerTopProductDTO> topProducts;
}
