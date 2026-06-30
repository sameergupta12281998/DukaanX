package com.dukaanx.payment.serviceimpl;

import com.dukaanx.audit.service.AuditService;
import com.dukaanx.common.exception.BusinessException;
import com.dukaanx.common.exception.ResourceNotFoundException;
import com.dukaanx.common.response.PagedResponse;
import com.dukaanx.payment.dto.CreateOrderRequest;
import com.dukaanx.payment.dto.CreateOrderResponse;
import com.dukaanx.payment.dto.PaymentResponse;
import com.dukaanx.payment.dto.VerifyPaymentRequest;
import com.dukaanx.payment.entity.Payment;
import com.dukaanx.payment.mapper.PaymentMapper;
import com.dukaanx.payment.repository.PaymentRepository;
import com.dukaanx.payment.service.PaymentService;
import com.dukaanx.shop.entity.Shop;
import com.dukaanx.shop.repository.ShopRepository;
import com.dukaanx.subscription.entity.Subscription;
import com.dukaanx.subscription.entity.SubscriptionPlan;
import com.dukaanx.subscription.repository.SubscriptionPlanRepository;
import com.dukaanx.subscription.repository.SubscriptionRepository;
import com.dukaanx.subscription.service.SubscriptionService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final ShopRepository shopRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final SubscriptionPlanRepository planRepository;
    private final SubscriptionService subscriptionService;
    private final PaymentMapper paymentMapper;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    @Value("${app.razorpay.key-id}")
    private String razorpayKeyId;

    @Value("${app.razorpay.key-secret}")
    private String razorpayKeySecret;

    @Value("${app.razorpay.webhook-secret}")
    private String razorpayWebhookSecret;

    @Override
    @Transactional
    public CreateOrderResponse createOrder(UUID shopId, CreateOrderRequest request) {
        Shop shop = shopRepository.findById(shopId)
                .orElseThrow(() -> new ResourceNotFoundException("Shop", "id", shopId));

        SubscriptionPlan plan = planRepository.findById(request.getPlanId())
                .orElseThrow(() -> new ResourceNotFoundException("Plan", "id", request.getPlanId()));

        if (!plan.isActive()) {
            throw new BusinessException("Selected plan is no longer available", "PLAN_INACTIVE");
        }

        Subscription subscription = subscriptionRepository.findByShopId(shopId)
                .orElseThrow(() -> new ResourceNotFoundException("Subscription", "shopId", shopId));

        String razorpayOrderId = createRazorpayOrder(plan.getPrice(), plan.getCurrency());

        Payment payment = Payment.builder()
                .shop(shop)
                .subscription(subscription)
                .plan(plan)
                .amount(plan.getPrice())
                .currency(plan.getCurrency())
                .status("PENDING")
                .razorpayOrderId(razorpayOrderId)
                .build();
        payment = paymentRepository.save(payment);

        auditService.log("PAYMENT_ORDER_CREATED", "Payment", payment.getId().toString(),
                String.format("Order created for plan: %s, amount: %s", plan.getName(), plan.getPrice()));

        log.info("Razorpay order created: {} for shop: {}", razorpayOrderId, shopId);

        return CreateOrderResponse.builder()
                .paymentId(payment.getId())
                .razorpayOrderId(razorpayOrderId)
                .amount(plan.getPrice())
                .currency(plan.getCurrency())
                .planName(plan.getName())
                .razorpayKeyId(razorpayKeyId)
                .build();
    }

    @Override
    @Transactional
    public PaymentResponse verifyPayment(UUID shopId, VerifyPaymentRequest request) {
        Payment payment = paymentRepository
                .findByRazorpayOrderId(request.getRazorpayOrderId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Payment", "orderId", request.getRazorpayOrderId()));

        if (!payment.getShop().getId().equals(shopId)) {
            throw new BusinessException("Payment does not belong to this shop", "PAYMENT_MISMATCH");
        }

        if ("CAPTURED".equals(payment.getStatus())) {
            throw new BusinessException("Payment already verified", "ALREADY_VERIFIED");
        }

        boolean valid = verifyRazorpaySignature(
                request.getRazorpayOrderId(),
                request.getRazorpayPaymentId(),
                request.getRazorpaySignature(),
                razorpayKeySecret);

        if (!valid) {
            payment.setStatus("FAILED");
            payment.setFailureReason("Signature verification failed");
            paymentRepository.save(payment);
            auditService.log("PAYMENT_FAILED", "Payment", payment.getId().toString(),
                    "Signature mismatch for order: " + request.getRazorpayOrderId());
            throw new BusinessException("Payment verification failed. Invalid signature.", "INVALID_SIGNATURE");
        }

        payment.setRazorpayPaymentId(request.getRazorpayPaymentId());
        payment.setRazorpaySignature(request.getRazorpaySignature());
        payment.setStatus("CAPTURED");
        payment.setPaidAt(Instant.now());
        payment = paymentRepository.save(payment);

        subscriptionService.activateSubscription(
                shopId, payment.getPlan().getId(), request.getRazorpayPaymentId());

        auditService.log("PAYMENT_SUCCESS", "Payment", payment.getId().toString(),
                String.format("Payment captured: %s, amount: %s",
                        request.getRazorpayPaymentId(), payment.getAmount()));

        log.info("Payment verified and subscription activated for shop: {}", shopId);
        return paymentMapper.toResponse(payment);
    }

    @Override
    @Transactional
    public void handleWebhook(String payload, String razorpaySignature) {
        if (!verifyWebhookSignature(payload, razorpaySignature, razorpayWebhookSecret)) {
            log.warn("Invalid Razorpay webhook signature received");
            throw new BusinessException("Invalid webhook signature", "INVALID_WEBHOOK");
        }

        try {
            JsonNode json = objectMapper.readTree(payload);
            String event = json.path("event").asText();
            log.info("Razorpay webhook received: {}", event);

            JsonNode entity = json.path("payload").path("payment").path("entity");

            if ("payment.captured".equals(event)) {
                String orderId = entity.path("order_id").asText();
                String paymentId = entity.path("id").asText();

                paymentRepository.findByRazorpayOrderId(orderId).ifPresent(payment -> {
                    if (!"CAPTURED".equals(payment.getStatus())) {
                        payment.setRazorpayPaymentId(paymentId);
                        payment.setStatus("CAPTURED");
                        payment.setPaidAt(Instant.now());
                        paymentRepository.save(payment);
                        subscriptionService.activateSubscription(
                                payment.getShop().getId(),
                                payment.getPlan().getId(),
                                paymentId);
                        log.info("Subscription activated via webhook for order: {}", orderId);
                    }
                });

            } else if ("payment.failed".equals(event)) {
                String orderId = entity.path("order_id").asText();
                String errorDesc = entity.path("error_description").asText("Payment failed");

                paymentRepository.findByRazorpayOrderId(orderId).ifPresent(payment -> {
                    payment.setStatus("FAILED");
                    payment.setFailureReason(errorDesc);
                    paymentRepository.save(payment);
                    log.warn("Payment failed via webhook for order: {}", orderId);
                });
            }
        } catch (Exception ex) {
            log.error("Failed to process Razorpay webhook: {}", ex.getMessage());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<PaymentResponse> getPaymentHistory(UUID shopId, Pageable pageable) {
        Page<Payment> page = paymentRepository.findByShopIdWithPlan(shopId, pageable);
        List<PaymentResponse> content = page.getContent().stream()
                .map(paymentMapper::toResponse).toList();
        return PagedResponse.of(page, content);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<PaymentResponse> getAllPayments(String status, Pageable pageable) {
        Page<Payment> page = status != null
                ? paymentRepository.findByStatus(status, pageable)
                : paymentRepository.findAll(pageable);
        List<PaymentResponse> content = page.getContent().stream()
                .map(paymentMapper::toResponse).toList();
        return PagedResponse.of(page, content);
    }

    private String createRazorpayOrder(BigDecimal amount, String currency) {
        try {
            if (razorpayKeyId == null || razorpayKeyId.isBlank()) {
                log.warn("Razorpay key not configured — using mock order ID");
                return "order_mock_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
            }

            long amountInPaise = amount.multiply(BigDecimal.valueOf(100)).longValue();

            String body = objectMapper.writeValueAsString(Map.of(
                    "amount", amountInPaise,
                    "currency", currency,
                    "payment_capture", 1));

            String credentials = Base64.getEncoder()
                    .encodeToString((razorpayKeyId + ":" + razorpayKeySecret)
                            .getBytes(StandardCharsets.UTF_8));

            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.razorpay.com/v1/orders"))
                    .header("Authorization", "Basic " + credentials)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();

            HttpResponse<String> response = HttpClient.newHttpClient()
                    .send(httpRequest, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                log.error("Razorpay order API returned {}: {}", response.statusCode(), response.body());
                throw new BusinessException("Failed to create Razorpay order", "RAZORPAY_ORDER_FAILED");
            }

            return objectMapper.readTree(response.body()).path("id").asText();

        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("Razorpay order creation failed: {}", ex.getMessage());
            throw new BusinessException("Payment service unavailable. Please try again.", "RAZORPAY_ERROR");
        }
    }

    private boolean verifyRazorpaySignature(String orderId, String paymentId,
                                              String signature, String secret) {
        try {
            String data = orderId + "|" + paymentId;
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] hash = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash).equals(signature);
        } catch (Exception ex) {
            log.error("Signature verification error: {}", ex.getMessage());
            return false;
        }
    }

    private boolean verifyWebhookSignature(String payload, String signature, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] hash = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash).equals(signature);
        } catch (Exception ex) {
            log.error("Webhook signature error: {}", ex.getMessage());
            return false;
        }
    }
}
