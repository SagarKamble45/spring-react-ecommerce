
package com.sagark.ecommerce.project.Controller;

import com.razorpay.RazorpayException;
import com.sagark.ecommerce.project.config.AppConstants;
import com.sagark.ecommerce.project.exceptions.APIException;
import com.sagark.ecommerce.project.model.Cart;
import com.sagark.ecommerce.project.paylod.*;
import com.sagark.ecommerce.project.repositories.CartRepository;
import com.sagark.ecommerce.project.service.OrderPricingService;
import com.sagark.ecommerce.project.service.OrderService;
import com.sagark.ecommerce.project.service.RazorpayService;
import com.sagark.ecommerce.project.service.StripeService;
import com.sagark.ecommerce.project.util.AuthUtil;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api")
public class OrderController {

    @Autowired
    private OrderService orderService;

    @Autowired
    private AuthUtil authUtil;

    @Autowired
    private RazorpayService razorpayService;

    @Autowired
    private StripeService stripeService;

    @Autowired
    private CartRepository cartRepository;

    // Shared pricing calculation used by both payment providers.
    @Autowired
    private OrderPricingService orderPricingService;


    // Select the appropriate payment verification method.
    private void verifyPayment(
            String paymentMethod,
            String emailId,
            OrderRequestDTO orderRequestDTO
    ) {

        if ("razorpay".equalsIgnoreCase(paymentMethod)) {

            verifyRazorpayPayment(emailId, orderRequestDTO);

        } else if ("online".equalsIgnoreCase(paymentMethod)
                || "stripe".equalsIgnoreCase(paymentMethod)) {

            verifyStripePayment(emailId, orderRequestDTO);

        } else {
            throw new APIException("Unsupported payment method");
        }
    }


    // Razorpay payment verification.
    private void verifyRazorpayPayment(
            String emailId,
            OrderRequestDTO orderRequestDTO
    ) {

        Cart cart = cartRepository.findCartByEmail(emailId);

        if (cart == null || cart.getCartItems().isEmpty()) {
            throw new APIException("Cart is empty");
        }

        // Include delivery charges in the expected payment amount.
        double finalAmount = orderPricingService.calculateFinalAmount(
                cart.getTotalPrice()
        );

        Long expectedAmount = Math.round(finalAmount * 100);

        try {

            RazorpayPaymentDetailsDTO verifiedPayment =
                    razorpayService.verifyPayment(
                            orderRequestDTO.getRazorpayOrderId(),
                            orderRequestDTO.getRazorpayPaymentId(),
                            orderRequestDTO.getRazorpaySignature(),
                            emailId,
                            cart.getCartId(),
                            expectedAmount
                    );

            orderRequestDTO.setPgName("Razorpay");
            orderRequestDTO.setPgPaymentId(verifiedPayment.getPaymentId());
            orderRequestDTO.setPgStatus(verifiedPayment.getStatus());
            orderRequestDTO.setPgResponseMessage(
                    "Razorpay payment verified successfully"
            );

        } catch (RazorpayException e) {

            throw new APIException(
                    "Razorpay payment verification failed: " + e.getMessage()
            );
        }
    }


    // Stripe payment verification.
    private void verifyStripePayment(
            String emailId,
            OrderRequestDTO orderRequestDTO
    ) {

        Cart cart = cartRepository.findCartByEmail(emailId);

        if (cart == null || cart.getCartItems().isEmpty()) {
            throw new APIException("Cart is empty");
        }

        // Include delivery charges in the expected payment amount.
        double finalAmount = orderPricingService.calculateFinalAmount(
                cart.getTotalPrice()
        );

        Long expectedAmount = Math.round(finalAmount * 100);

        try {

            PaymentIntent verifiedPayment =
                    stripeService.verifyPaymentIntent(
                            orderRequestDTO.getPgPaymentId(),
                            emailId,
                            expectedAmount,
                            cart.getCartId()
                    );

            orderRequestDTO.setPgName("Stripe");
            orderRequestDTO.setPgPaymentId(verifiedPayment.getId());
            orderRequestDTO.setPgStatus(verifiedPayment.getStatus());
            orderRequestDTO.setPgResponseMessage(
                    "Stripe payment verified successfully"
            );

        } catch (StripeException e) {

            throw new APIException(
                    "Stripe payment verification failed: " + e.getMessage()
            );
        }
    }


    // Create an order after successful payment verification.
    @PostMapping("/order/users/payments/{paymentMethod}")
    public ResponseEntity<OrderDTO> orderProducts(
            @PathVariable String paymentMethod,
            @RequestBody OrderRequestDTO orderRequestDTO,
            Authentication authentication
    ) {

        String emailId = authUtil.loggedInEmail();
        String username = authentication.getName();

        // Verify payment through the appropriate provider.
        verifyPayment(paymentMethod, emailId, orderRequestDTO);

        OrderDTO orderDTO = orderService.placeOrder(
                emailId,
                username,
                orderRequestDTO.getAddressId(),
                paymentMethod,
                orderRequestDTO.getPgName(),
                orderRequestDTO.getPgPaymentId(),
                orderRequestDTO.getPgStatus(),
                orderRequestDTO.getPgResponseMessage()
        );

        return new ResponseEntity<>(orderDTO, HttpStatus.CREATED);
    }


    // Admin: Get all orders.
    @GetMapping("/admin/orders")
    public ResponseEntity<OrderResponse> getAllOrders(
            @RequestParam(
                    name = "pageNumber",
                    defaultValue = AppConstants.PAGE_NUMBER,
                    required = false
            ) Integer pageNumber,

            @RequestParam(
                    name = "pageSize",
                    defaultValue = AppConstants.PAGE_SIZE,
                    required = false
            ) Integer pageSize,

            @RequestParam(
                    name = "sortBy",
                    defaultValue = AppConstants.SORT_ORDERS_BY,
                    required = false
            ) String sortBy,

            @RequestParam(
                    name = "sortOrder",
                    defaultValue = AppConstants.SORT_DIR,
                    required = false
            ) String sortOrder
    ) {

        OrderResponse orderResponse = orderService.getAllOrders(
                pageNumber, pageSize, sortBy, sortOrder
        );

        return new ResponseEntity<>(orderResponse, HttpStatus.OK);
    }


    // Admin: Update order status.
    @PutMapping("/admin/orders/{orderId}/status")
    public ResponseEntity<OrderDTO> updateOrderStatus(
            @PathVariable Long orderId,
            @RequestBody OrderStatusUpdateDto orderStatusUpdateDto
    ) {

        OrderDTO order = orderService.updateOrder(
                orderId,
                orderStatusUpdateDto.getStatus()
        );

        return new ResponseEntity<>(order, HttpStatus.OK);
    }


    // Admin: Get order statistics.
    @GetMapping("/admin/orderStats")
    public ResponseEntity<OrderStatsDTO> getOrderStats() {

        OrderStatsDTO orderStatsDTO = orderService.getOrderStats();

        return new ResponseEntity<>(orderStatsDTO, HttpStatus.OK);
    }


    // Admin: Get the latest five orders.
    @GetMapping("/admin/orders/recent")
    public ResponseEntity<List<RecentOrderDTO>> getLatestFiveOrders() {

        List<RecentOrderDTO> recentOrderDto =
                orderService.getLatestFiveOrders();

        return new ResponseEntity<>(recentOrderDto, HttpStatus.OK);
    }


    // Customer: Get order history with filters and pagination.
    @GetMapping("/user/orders")
    public ResponseEntity<OrderResponse> getMyOrders(
            @RequestParam(
                    name = "pageNumber",
                    defaultValue = "0",
                    required = false
            ) Integer pageNumber,

            @RequestParam(
                    name = "pageSize",
                    defaultValue = "10",
                    required = false
            ) Integer pageSize,

            @RequestParam(
                    name = "sortBy",
                    defaultValue = "orderDate",
                    required = false
            ) String sortBy,

            @RequestParam(
                    name = "sortOrder",
                    defaultValue = "desc",
                    required = false
            ) String sortOrder,

            @RequestParam(
                    name = "status",
                    defaultValue = "ALL",
                    required = false
            ) String status,

            @RequestParam(
                    name = "fromDate",
                    required = false
            )
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fromDate,

            @RequestParam(
                    name = "toDate",
                    required = false
            )
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate toDate
    ) {

        String email = authUtil.loggedInEmail();

        OrderResponse orderResponse = orderService.getMyOrders(
                email,
                pageNumber,
                pageSize,
                sortBy,
                sortOrder,
                status,
                fromDate,
                toDate
        );

        return new ResponseEntity<>(orderResponse, HttpStatus.OK);
    }
}
