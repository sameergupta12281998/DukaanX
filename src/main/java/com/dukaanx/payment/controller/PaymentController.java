package com.dukaanx.payment.controller;

import com.dukaanx.common.constants.AppConstants;
import com.dukaanx.common.response.ApiResponse;
import com.dukaanx.common.response.PagedResponse;
import com.dukaanx.payment.dto.CreateOrderRequest;
import com.dukaanx.payment.dto.CreateOrderResponse;
import com.dukaanx.payment.dto.PaymentResponse;
import com.dukaanx.payment.dto.VerifyPaymentRequest;
import com.dukaanx.payment.service.PaymentService;
import com.dukaanx.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping(AppConstants.PAYMENT_API)
@RequiredArgsConstructor
@Tag(name = "Payment", description = "Razorpay subscription payment APIs")
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/create-order")
    @Operation(summary = "Create a Razorpay order for subscription payment",
               security = @SecurityRequirement(name = "BearerAuth"))
    @PreAuthorize("hasRole('SHOP_OWNER')")
    public ResponseEntity<ApiResponse<CreateOrderResponse>> createOrder(
            @Valid @RequestBody CreateOrderRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        CreateOrderResponse response = paymentService.createOrder(principal.getShopId(), request);
        return ResponseEntity.ok(ApiResponse.success("Order created", response));
    }

    @PostMapping("/verify")
    @Operation(summary = "Verify Razorpay payment and activate subscription",
               security = @SecurityRequirement(name = "BearerAuth"))
    @PreAuthorize("hasRole('SHOP_OWNER')")
    public ResponseEntity<ApiResponse<PaymentResponse>> verifyPayment(
            @Valid @RequestBody VerifyPaymentRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        PaymentResponse response = paymentService.verifyPayment(principal.getShopId(), request);
        return ResponseEntity.ok(ApiResponse.success("Payment verified. Subscription activated.", response));
    }

    @PostMapping("/webhook")
    @Operation(summary = "Razorpay webhook endpoint (no auth — verified by signature)")
    public ResponseEntity<ApiResponse<Void>> handleWebhook(
            @RequestBody String payload,
            @RequestHeader("X-Razorpay-Signature") String signature) {
        paymentService.handleWebhook(payload, signature);
        return ResponseEntity.ok(ApiResponse.success("Webhook processed"));
    }

    @GetMapping("/history")
    @Operation(summary = "Get payment history for my shop",
               security = @SecurityRequirement(name = "BearerAuth"))
    @PreAuthorize("hasRole('SHOP_OWNER')")
    public ResponseEntity<ApiResponse<PagedResponse<PaymentResponse>>> getPaymentHistory(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserPrincipal principal) {
        PagedResponse<PaymentResponse> response = paymentService.getPaymentHistory(
                principal.getShopId(),
                PageRequest.of(page, Math.min(size, 100), Sort.by("createdAt").descending()));
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping
    @Operation(summary = "[Admin] List all payments",
               security = @SecurityRequirement(name = "BearerAuth"))
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PagedResponse<PaymentResponse>>> getAllPayments(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PagedResponse<PaymentResponse> response = paymentService.getAllPayments(
                status,
                PageRequest.of(page, Math.min(size, 100), Sort.by("createdAt").descending()));
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/{shopId}/history")
    @Operation(summary = "[Admin] Get payment history for any shop",
               security = @SecurityRequirement(name = "BearerAuth"))
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PagedResponse<PaymentResponse>>> getShopPaymentHistory(
            @PathVariable UUID shopId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PagedResponse<PaymentResponse> response = paymentService.getPaymentHistory(
                shopId,
                PageRequest.of(page, Math.min(size, 100), Sort.by("createdAt").descending()));
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
