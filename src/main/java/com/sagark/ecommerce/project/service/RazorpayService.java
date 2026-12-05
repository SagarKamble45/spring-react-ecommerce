package com.sagark.ecommerce.project.service;

import com.razorpay.RazorpayException;
import com.sagark.ecommerce.project.paylod.RazorpayOrderResponseDTO;
import com.sagark.ecommerce.project.paylod.RazorpayPaymentDetailsDTO;
import org.springframework.stereotype.Service;


public interface RazorpayService {

    RazorpayOrderResponseDTO createOrder(
            Double amountInRupees,
            String email,
            Long cartId
    ) throws RazorpayException;

    boolean verifySignature(
            String razorpayOrderId,
            String razorpayPaymentId,
            String razorpaySignature
    ) throws RazorpayException;

    RazorpayPaymentDetailsDTO fetchPaymentDetails(
            String paymentId
    ) throws RazorpayException;

    RazorpayPaymentDetailsDTO verifyPayment(
            String razorpayOrderId,
            String razorpayPaymentId,
            String razorpaySignature,
            String email,
            Long cartId,
            Long expectedAmount
    ) throws RazorpayException;
}