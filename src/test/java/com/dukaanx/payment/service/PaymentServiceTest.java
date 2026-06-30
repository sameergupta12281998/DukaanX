package com.dukaanx.payment.service;

import com.dukaanx.audit.service.AuditService;
import com.dukaanx.common.exception.BusinessException;
import com.dukaanx.common.exception.ResourceNotFoundException;
import com.dukaanx.payment.dto.VerifyPaymentRequest;
import com.dukaanx.payment.entity.Payment;
import com.dukaanx.payment.mapper.PaymentMapper;
import com.dukaanx.payment.repository.PaymentRepository;
import com.dukaanx.payment.serviceimpl.PaymentServiceImpl;
import com.dukaanx.shop.entity.Shop;
import com.dukaanx.shop.repository.ShopRepository;
import com.dukaanx.subscription.entity.SubscriptionPlan;
import com.dukaanx.subscription.repository.SubscriptionPlanRepository;
import com.dukaanx.subscription.repository.SubscriptionRepository;
import com.dukaanx.subscription.service.SubscriptionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("PaymentService Unit Tests")
class PaymentServiceTest {

    @Mock private PaymentRepository paymentRepository;
    @Mock private ShopRepository shopRepository;
    @Mock private SubscriptionRepository subscriptionRepository;
    @Mock private SubscriptionPlanRepository planRepository;
    @Mock private SubscriptionService subscriptionService;
    @Mock private PaymentMapper paymentMapper;
    @Mock private AuditService auditService;

    @InjectMocks private PaymentServiceImpl paymentService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private void injectObjectMapper() {
        ReflectionTestUtils.setField(paymentService, "objectMapper", objectMapper);
        ReflectionTestUtils.setField(paymentService, "razorpayKeyId", "");
        ReflectionTestUtils.setField(paymentService, "razorpayKeySecret", "secret");
        ReflectionTestUtils.setField(paymentService, "razorpayWebhookSecret", "webhooksecret");
    }

    private Payment buildPayment(UUID shopId, String status) {
        Shop shop = Shop.builder().id(shopId).build();
        SubscriptionPlan plan = SubscriptionPlan.builder()
                .id(UUID.randomUUID()).name("Starter")
                .price(BigDecimal.valueOf(49)).active(true).build();
        return Payment.builder()
                .id(UUID.randomUUID()).shop(shop).plan(plan)
                .amount(BigDecimal.valueOf(49)).currency("INR")
                .status(status).razorpayOrderId("order_test123")
                .build();
    }

    @Test
    @DisplayName("verifyPayment - throws when payment not found")
    void verifyPayment_notFound_throws() {
        injectObjectMapper();
        UUID shopId = UUID.randomUUID();
        VerifyPaymentRequest request = new VerifyPaymentRequest();
        request.setRazorpayOrderId("order_missing");
        request.setRazorpayPaymentId("pay_123");
        request.setRazorpaySignature("sig");

        when(paymentRepository.findByRazorpayOrderId("order_missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> paymentService.verifyPayment(shopId, request))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("verifyPayment - throws when payment belongs to different shop")
    void verifyPayment_wrongShop_throws() {
        injectObjectMapper();
        UUID shopId = UUID.randomUUID();
        UUID otherShopId = UUID.randomUUID();
        Payment payment = buildPayment(otherShopId, "PENDING");

        VerifyPaymentRequest request = new VerifyPaymentRequest();
        request.setRazorpayOrderId("order_test123");
        request.setRazorpayPaymentId("pay_123");
        request.setRazorpaySignature("sig");

        when(paymentRepository.findByRazorpayOrderId("order_test123"))
                .thenReturn(Optional.of(payment));

        assertThatThrownBy(() -> paymentService.verifyPayment(shopId, request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("does not belong");
    }

    @Test
    @DisplayName("verifyPayment - throws when already verified")
    void verifyPayment_alreadyCaptured_throws() {
        injectObjectMapper();
        UUID shopId = UUID.randomUUID();
        Payment payment = buildPayment(shopId, "CAPTURED");

        VerifyPaymentRequest request = new VerifyPaymentRequest();
        request.setRazorpayOrderId("order_test123");
        request.setRazorpayPaymentId("pay_123");
        request.setRazorpaySignature("sig");

        when(paymentRepository.findByRazorpayOrderId("order_test123"))
                .thenReturn(Optional.of(payment));

        assertThatThrownBy(() -> paymentService.verifyPayment(shopId, request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("already verified");
    }

    @Test
    @DisplayName("verifyPayment - throws on invalid signature")
    void verifyPayment_invalidSignature_marksFailedAndThrows() {
        injectObjectMapper();
        UUID shopId = UUID.randomUUID();
        Payment payment = buildPayment(shopId, "PENDING");

        VerifyPaymentRequest request = new VerifyPaymentRequest();
        request.setRazorpayOrderId("order_test123");
        request.setRazorpayPaymentId("pay_123");
        request.setRazorpaySignature("wrong_signature");

        when(paymentRepository.findByRazorpayOrderId("order_test123"))
                .thenReturn(Optional.of(payment));
        when(paymentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        assertThatThrownBy(() -> paymentService.verifyPayment(shopId, request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Invalid signature");

        assertThat(payment.getStatus()).isEqualTo("FAILED");
        assertThat(payment.getFailureReason()).isNotNull();
    }

    @Test
    @DisplayName("handleWebhook - throws on invalid webhook signature")
    void handleWebhook_invalidSignature_throws() {
        injectObjectMapper();
        assertThatThrownBy(() -> paymentService.handleWebhook("{}", "bad_sig"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Invalid webhook signature");
    }
}
