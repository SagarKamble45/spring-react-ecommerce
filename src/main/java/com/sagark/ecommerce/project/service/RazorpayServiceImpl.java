package com.sagark.ecommerce.project.service;

import com.razorpay.*;
import com.sagark.ecommerce.project.exceptions.APIException;
import com.sagark.ecommerce.project.paylod.RazorpayOrderResponseDTO;
import com.sagark.ecommerce.project.paylod.RazorpayPaymentDetailsDTO;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class RazorpayServiceImpl implements RazorpayService {

    @Autowired
    private RazorpayClient razorpayClient;

    @Value("${razorpay.key_id}")
    private String keyId;

    @Value("${razorpay.key_secret}")
    private String keySecret;


    @Override
    public RazorpayOrderResponseDTO createOrder(
            Double orderAmount,
            String email,
            Long cartId
    ) throws RazorpayException {

        if (orderAmount == null || orderAmount <= 0){
            throw new APIException("Invalid order amount");
        }

        int amount = (int) Math.round(orderAmount * 100);

        JSONObject notes = new JSONObject();
        notes.put("userEmail", email);
        notes.put("cartId", String.valueOf(cartId));

        JSONObject orderRequest = new JSONObject();
        orderRequest.put("amount", amount);
        orderRequest.put("currency","INR");
        orderRequest.put("receipt", "cart_" + cartId + "_" + System.currentTimeMillis());
        orderRequest.put("notes", notes);

        Order order = razorpayClient.orders.create(orderRequest);

        RazorpayOrderResponseDTO responseDTO = new RazorpayOrderResponseDTO();

        responseDTO.setRazorpayOrderId(order.get("id"));
        responseDTO.setAmount(amount);
        responseDTO.setCurrency("INR");
        responseDTO.setKeyId(keyId);

        return responseDTO;
    }


    @Override
    public boolean verifySignature(
            String razorpayOrderId,
            String razorpayPaymentId,
            String razorpaySignature
    ) throws RazorpayException {

        if (razorpayOrderId == null || razorpayPaymentId == null || razorpaySignature == null) {
            return false;   // treat missing fields as a failed verification, not a crash
        }

        JSONObject options = new JSONObject();
        options.put("razorpay_order_id", razorpayOrderId);
        options.put("razorpay_payment_id", razorpayPaymentId);
        options.put("razorpay_signature", razorpaySignature);

        return Utils.verifyPaymentSignature(options, keySecret);
    }

    @Override
    public RazorpayPaymentDetailsDTO fetchPaymentDetails(String paymentId) throws RazorpayException {
        com.razorpay.Payment payment = razorpayClient.payments.fetch(paymentId);

        RazorpayPaymentDetailsDTO rpDetailsDto = new RazorpayPaymentDetailsDTO();

        rpDetailsDto.setPaymentId(payment.get("id"));
        rpDetailsDto.setOrderId(payment.get("order_id"));
        rpDetailsDto.setAmount(payment.get("amount"));
        rpDetailsDto.setCurrency(payment.get("currency"));
        rpDetailsDto.setStatus(payment.get("status"));
        rpDetailsDto.setMethod(payment.get("method"));
        if ("card".equals(payment.get("method"))) {
            try {
                String cardHolderName = payment.get("card.name");
                rpDetailsDto.setCardHolderName(cardHolderName);
            } catch (Exception e) {
                rpDetailsDto.setCardHolderName(null);
            }
        }
        rpDetailsDto.setEmail(payment.get("email"));
        rpDetailsDto.setContact(payment.get("contact"));
        rpDetailsDto.setCaptured(payment.get("captured"));

        return rpDetailsDto;
    }

    @Override
    public RazorpayPaymentDetailsDTO verifyPayment(
            String razorpayOrderId,
            String razorpayPaymentId,
            String razorpaySignature,
            String email,
            Long cartId,
            Long expectedAmount
    ) throws RazorpayException {

        // Verify RazorPay signature
        boolean validSignature = verifySignature(
                razorpayOrderId,
                razorpayPaymentId,
                razorpaySignature
        );

        if (!validSignature){
            throw new APIException("Razorpay signature varification failed");
        }

        // Fetch the actual payment from Razorpay
        Payment payment = razorpayClient.payments.fetch(razorpayPaymentId);

        // Verify payment is linked to the supplied Razorpay order
        String actualOrderId = payment.get("order_id");

        if (!razorpayOrderId.equals(actualOrderId)){
            throw new APIException("Razorpay order ID mismatch");
        }

        // Verify payment amount
        Number paymentAmount = payment.get("amount");

        if (paymentAmount == null
                || paymentAmount.longValue() != expectedAmount){
            throw new APIException("Razorpay payment amount mismatch");
        }

        // verify currency
        String currency = payment.get("currency");

        if (!"INR".equalsIgnoreCase(currency)){
            throw new APIException("Razorpay payment currency mismatch");
        }

        // Verify that payment is captured.
        String status = payment.get("status");
        Object capturedValue = payment.get("captured");

        boolean captured = Boolean.parseBoolean(
                String.valueOf(capturedValue)
        );

        if (!"captured".equalsIgnoreCase(status) || !captured) {
            throw new APIException("Razorpay payment has not been captured");
        }

        // fetch the razorpay order and verify its amount and metadata
        Order razorpayOrder = razorpayClient.orders.fetch(razorpayOrderId);

        Number orderAmount = razorpayOrder.get("amount");

        if (orderAmount == null
                || orderAmount.longValue() != expectedAmount){
            throw new APIException("Razorpay order amount mismatch");
        }

        JSONObject notes = razorpayOrder.get("notes");

        if (notes == null
                || !email.equals(notes.optString("userEmail"))
                || !String.valueOf(cartId).equals(notes.optString("cartId"))
        ){
            throw new APIException("Razorpay order ownership verification failed");
        }

        // return verified payment details
        return fetchPaymentDetails(razorpayPaymentId);
    }
}
