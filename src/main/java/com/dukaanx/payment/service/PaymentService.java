package com.dukaanx.payment.service;

import com.dukaanx.common.response.PagedResponse;
import com.dukaanx.payment.dto.CreateOrderRequest;
import com.dukaanx.payment.dto.CreateOrderResponse;
import com.dukaanx.payment.dto.PaymentResponse;
import com.dukaanx.payment.dto.VerifyPaymentRequest;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface PaymentService {

    CreateOrderResponse createOrder(UUID shopId, CreateOrderRequest request);

    PaymentResponse verifyPayment(UUID shopId, VerifyPaymentRequest request);

    void handleWebhook(String payload, String razorpaySignature);

    PagedResponse<PaymentResponse> getPaymentHistory(UUID shopId, Pageable pageable);

    PagedResponse<PaymentResponse> getAllPayments(String status, Pageable pageable);
}
