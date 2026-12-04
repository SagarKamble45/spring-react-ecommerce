package com.sagark.ecommerce.project.service;

import com.sagark.ecommerce.project.paylod.SellerAnalyticsResponse;
import com.sagark.ecommerce.project.paylod.SellerDashboardResponse;

import java.time.LocalDate;

public interface SellerDashboardService {

    // get dashboard statistics and widgets for the logged-in seller
    SellerDashboardResponse getSellerDashboard(String email);

    SellerAnalyticsResponse getSellerAnalytics(String email, LocalDate startDate, LocalDate endDate);
}
