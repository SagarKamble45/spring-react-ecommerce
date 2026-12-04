package com.sagark.ecommerce.project.Controller;

import com.sagark.ecommerce.project.exceptions.APIException;
import com.sagark.ecommerce.project.paylod.SellerAnalyticsResponse;
import com.sagark.ecommerce.project.paylod.SellerDashboardResponse;
import com.sagark.ecommerce.project.service.SellerDashboardService;
import com.sagark.ecommerce.project.util.AuthUtil;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.ZoneId;

@RestController
@RequestMapping("/api/seller")
public class SellerDashboardController {

    private final SellerDashboardService sellerDashboardService;
    private final AuthUtil authUtil;

    public SellerDashboardController(SellerDashboardService sellerDashboardService, AuthUtil authUtil) {
        this.sellerDashboardService = sellerDashboardService;
        this.authUtil = authUtil;
    }

    // Get dashboard statistics for the currently logged-in seller
    @GetMapping("/dashboard")
    public ResponseEntity<SellerDashboardResponse> getSellerDashboard(){

        // Get authenticated seller's email
        String email = authUtil.loggedInEmail();

        // Fetch seller dashboard information
        SellerDashboardResponse response = sellerDashboardService.getSellerDashboard(email);

        return ResponseEntity.ok(response);
    }

    // get analytics information for the currently logged-in seller
    @GetMapping("/analytics")
    public ResponseEntity<SellerAnalyticsResponse> getSellerAnalytics(

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fromDate,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate toDate
    ) {

        String email = authUtil.loggedInEmail();

        // Default to the last 30 days if dates are not provided.
        LocalDate endDate = toDate != null
                ? toDate
                : LocalDate.now(ZoneId.of("Asia/Kolkata"));

        LocalDate startDate = fromDate != null
                ? fromDate
                : endDate.minusDays(29);

        SellerAnalyticsResponse response =
                sellerDashboardService.getSellerAnalytics(
                        email,
                        startDate,
                        endDate
                );

        return ResponseEntity.ok(response);
    }
}
