package com.dukaanx.notification.service;

public interface NotificationService {

    void sendLoginOtp(String mobile, String otp);

    void sendLoginOtpEmail(String email, String username, String otp);

    void sendRegistrationOtpEmail(String email, String ownerName, String otp);

    void sendForgotPasswordOtp(String mobile, String otp);

    void sendMobileVerificationOtp(String mobile, String otp);

    void sendWelcomeEmail(String email, String name);

    void sendEmailVerification(String email, String name, String token);

    void sendPasswordResetEmail(String email, String name, String otp);

    void sendWhatsAppInvoice(String mobile, String invoiceUrl, String customerName, String amount);

    void sendWhatsAppEstimate(String mobile, String estimateUrl, String customerName, String amount);

    void sendOutstandingReminder(String mobile, String customerName, String amount, String shopName);

    void sendPaymentReminder(String mobile, String customerName, String amount, String dueDate);
}
