
package com.sagark.ecommerce.project.Controller;

import com.razorpay.RazorpayException;
import com.sagark.ecommerce.project.exceptions.ResourceNotFoundException;
import com.sagark.ecommerce.project.model.Cart;
import com.sagark.ecommerce.project.paylod.RazorpayOrderResponseDTO;
import com.sagark.ecommerce.project.paylod.RazorpayPaymentDetailsDTO;
import com.sagark.ecommerce.project.paylod.StripePaymentDTO;
import com.sagark.ecommerce.project.repositories.CartRepository;
import com.sagark.ecommerce.project.service.OrderPricingService;
import com.sagark.ecommerce.project.service.RazorpayService;
import com.sagark.ecommerce.project.service.StripeService;
import com.sagark.ecommerce.project.util.AuthUtil;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    @Autowired
    private RazorpayService razorpayService;

    @Autowired
    private StripeService stripeService;

    @Autowired
    private CartRepository cartRepository;

    @Autowired
    private AuthUtil authUtil;

    @Autowired
    private OrderPricingService orderPricingService;


    // Razorpay: Create Order.
    @PostMapping("/razorpay/orders")
    public ResponseEntity<RazorpayOrderResponseDTO> createRazorpayOrder()
            throws RazorpayException {

        String emailId = authUtil.loggedInEmail();

        Cart cart = getValidCart(emailId);

        // Calculate final payable amount, including delivery.
        double finalAmount = orderPricingService.calculateFinalAmount(
                cart.getTotalPrice()
        );

        RazorpayOrderResponseDTO response =
                razorpayService.createOrder(
                        finalAmount,
                        emailId,
                        cart.getCartId()
                );

        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }


    // Razorpay: Fetch Payment Details.
    @GetMapping("/razorpay/payments/{paymentId}")
    public ResponseEntity<RazorpayPaymentDetailsDTO> getRazorpayPaymentDetails(
            @PathVariable String paymentId
    ) throws RazorpayException {

        RazorpayPaymentDetailsDTO paymentDetails =
                razorpayService.fetchPaymentDetails(paymentId);

        return new ResponseEntity<>(paymentDetails, HttpStatus.OK);
    }


    // Stripe: Create Client Secret.
    @PostMapping("/stripe/client-secret")
    public ResponseEntity<String> createStripeClientSecret(
            @RequestBody StripePaymentDTO stripePaymentDto
    ) throws StripeException {

        String emailId = authUtil.loggedInEmail();

        Cart cart = getValidCart(emailId);

        // Calculate final payable amount, including delivery.
        double finalAmount = orderPricingService.calculateFinalAmount(
                cart.getTotalPrice()
        );

        // Never trust the amount or customer details sent by the frontend.
        stripePaymentDto.setAmount(finalAmount);
        stripePaymentDto.setEmail(emailId);
        stripePaymentDto.setName(cart.getUser().getUserName());
        stripePaymentDto.setCurrency("INR");
        stripePaymentDto.setDescription("Order for " + emailId);

        stripePaymentDto.setMetadata(
                Map.of("cartId", String.valueOf(cart.getCartId()))
        );

        PaymentIntent paymentIntent =
                stripeService.paymentIntent(stripePaymentDto);

        return new ResponseEntity<>(
                paymentIntent.getClientSecret(),
                HttpStatus.CREATED
        );
    }


    // Retrieve and validate the logged-in user's cart.
    private Cart getValidCart(String emailId) {

        Cart cart = cartRepository.findCartByEmail(emailId);

        if (cart == null || cart.getCartItems() == null
                || cart.getCartItems().isEmpty()) {

            throw new ResourceNotFoundException("Cart", "email", emailId);
        }

        return cart;
    }
}
