package com.dukaanx.notification.serviceimpl;

import com.dukaanx.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import jakarta.mail.internet.MimeMessage;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final JavaMailSender mailSender;

    @Value("${app.sms.api-key}")
    private String smsApiKey;

    @Value("${app.sms.sender-id}")
    private String smsSenderId;

    @Value("${app.sms.api-url}")
    private String smsApiUrl;

    @Value("${app.whatsapp.api-url}")
    private String whatsappApiUrl;

    @Value("${app.whatsapp.api-token}")
    private String whatsappApiToken;

    @Value("${app.mail.from}")
    private String mailFrom;

    @Value("${app.mail.from-name}")
    private String mailFromName;

    @Async
    @Override
    public void sendLoginOtp(String mobile, String otp) {
        String message = String.format("Your DukaanX login OTP is: %s. Valid for 10 minutes. Do not share with anyone.", otp);
        sendSms(mobile, message);
    }

    @Async
    @Override
    public void sendLoginOtpEmail(String email, String username, String otp) {
        String subject = "DukaanX — New Device Login OTP";
        String body = buildLoginOtpEmailBody(username, otp);
        sendEmail(email, subject, body);
    }

    @Async
    @Override
    public void sendRegistrationOtpEmail(String email, String ownerName, String otp) {
        String subject = "DukaanX — Verify your email to complete registration";
        String body = buildRegistrationOtpEmailBody(ownerName, otp);
        sendEmail(email, subject, body);
    }

    @Async
    @Override
    public void sendForgotPasswordOtp(String mobile, String otp) {
        String message = String.format("Your DukaanX password reset OTP is: %s. Valid for 10 minutes. Do not share with anyone.", otp);
        sendSms(mobile, message);
    }

    @Async
    @Override
    public void sendMobileVerificationOtp(String mobile, String otp) {
        String message = String.format("Your DukaanX mobile verification OTP is: %s. Valid for 10 minutes.", otp);
        sendSms(mobile, message);
    }

    @Async
    @Override
    public void sendWelcomeEmail(String email, String name) {
        String subject = "Welcome to DukaanX!";
        String body = buildWelcomeEmailBody(name);
        sendEmail(email, subject, body);
    }

    @Async
    @Override
    public void sendEmailVerification(String email, String name, String token) {
        String subject = "Verify your DukaanX email address";
        String body = buildEmailVerificationBody(name, token);
        sendEmail(email, subject, body);
    }

    @Async
    @Override
    public void sendPasswordResetEmail(String email, String name, String otp) {
        String subject = "DukaanX Password Reset OTP";
        String body = buildPasswordResetEmailBody(name, otp);
        sendEmail(email, subject, body);
    }

    @Async
    @Override
    public void sendWhatsAppInvoice(String mobile, String invoiceUrl, String customerName, String amount) {
        String message = String.format("Dear %s, your invoice of ₹%s is ready. Download: %s", customerName, amount, invoiceUrl);
        sendWhatsApp(mobile, message);
    }

    @Async
    @Override
    public void sendWhatsAppEstimate(String mobile, String estimateUrl, String customerName, String amount) {
        String message = String.format("Dear %s, your estimate of ₹%s is ready. Download: %s", customerName, amount, estimateUrl);
        sendWhatsApp(mobile, message);
    }

    @Async
    @Override
    public void sendOutstandingReminder(String mobile, String customerName, String amount, String shopName) {
        String message = String.format("Dear %s, you have an outstanding balance of ₹%s with %s. Please clear at your earliest.", customerName, amount, shopName);
        sendWhatsApp(mobile, message);
    }

    @Async
    @Override
    public void sendPaymentReminder(String mobile, String customerName, String amount, String dueDate) {
        String message = String.format("Dear %s, your payment of ₹%s is due on %s. Please make the payment on time.", customerName, amount, dueDate);
        sendWhatsApp(mobile, message);
    }

    private void sendSms(String mobile, String message) {
        try {
            if (smsApiKey == null || smsApiKey.isBlank()) {
                log.warn("SMS API key not configured. Skipping SMS to {}", mobile);
                return;
            }
            RestTemplate restTemplate = new RestTemplate();
            Map<String, String> params = new HashMap<>();
            params.put("authorization", smsApiKey);
            params.put("message", message);
            params.put("language", "english");
            params.put("route", "q");
            params.put("numbers", mobile);
            String url = smsApiUrl + "?authorization={authorization}&message={message}&language={language}&route={route}&numbers={numbers}";
            restTemplate.getForObject(url, String.class, params);
            log.info("SMS sent to: {}", mobile);
        } catch (Exception ex) {
            log.error("Failed to send SMS to {}: {}", mobile, ex.getMessage());
        }
    }

    private void sendEmail(String to, String subject, String htmlBody) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(mailFrom, mailFromName);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlBody, true);
            mailSender.send(message);
            log.info("Email sent to: {}", to);
        } catch (Exception ex) {
            log.error("Failed to send email to {}: {}", to, ex.getMessage());
        }
    }

    private void sendWhatsApp(String mobile, String message) {
        try {
            if (whatsappApiUrl == null || whatsappApiUrl.isBlank()) {
                log.warn("WhatsApp API not configured. Skipping message to {}", mobile);
                return;
            }
            RestTemplate restTemplate = new RestTemplate();
            Map<String, String> request = new HashMap<>();
            request.put("mobile", "91" + mobile);
            request.put("message", message);
            org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
            headers.set("Authorization", "Bearer " + whatsappApiToken);
            headers.setContentType(org.springframework.http.MediaType.APPLICATION_JSON);
            org.springframework.http.HttpEntity<Map<String, String>> entity = new org.springframework.http.HttpEntity<>(request, headers);
            restTemplate.postForObject(whatsappApiUrl, entity, String.class);
            log.info("WhatsApp message sent to: {}", mobile);
        } catch (Exception ex) {
            log.error("Failed to send WhatsApp to {}: {}", mobile, ex.getMessage());
        }
    }

    private String buildWelcomeEmailBody(String name) {
        return """
                <html><body>
                <h2>Welcome to DukaanX, %s!</h2>
                <p>Your shop management account has been created successfully.</p>
                <p>You can now manage your inventory, billing, customers and more.</p>
                <p>Thank you for choosing DukaanX.</p>
                </body></html>
                """.formatted(name);
    }

    private String buildEmailVerificationBody(String name, String token) {
        return """
                <html><body>
                <h2>Hi %s,</h2>
                <p>Please verify your email address using the OTP below:</p>
                <h1 style="letter-spacing: 5px;">%s</h1>
                <p>This OTP is valid for 10 minutes.</p>
                <p>If you did not create a DukaanX account, please ignore this email.</p>
                </body></html>
                """.formatted(name, token);
    }

    private String buildPasswordResetEmailBody(String name, String otp) {
        return """
                <html><body>
                <h2>Hi %s,</h2>
                <p>Your password reset OTP is:</p>
                <h1 style="letter-spacing: 5px;">%s</h1>
                <p>This OTP is valid for 10 minutes. Do not share it with anyone.</p>
                <p>If you did not request a password reset, please ignore this email.</p>
                </body></html>
                """.formatted(name, otp);
    }

    private String buildLoginOtpEmailBody(String username, String otp) {
        return """
                <html><body>
                <h2>Hi %s,</h2>
                <p>We noticed a login attempt from a new device. Your verification OTP is:</p>
                <h1 style="letter-spacing: 5px;">%s</h1>
                <p>This OTP is valid for 10 minutes. Do not share it with anyone.</p>
                <p>If this wasn't you, please secure your account by changing your password.</p>
                </body></html>
                """.formatted(username, otp);
    }

    private String buildRegistrationOtpEmailBody(String ownerName, String otp) {
        return """
                <html><body>
                <h2>Hi %s,</h2>
                <p>Welcome to DukaanX! Use the code below to verify your email and finish creating your account:</p>
                <h1 style="letter-spacing: 5px;">%s</h1>
                <p>This OTP is valid for 10 minutes. Your account will not be created until you verify it.</p>
                <p>If you didn't try to register on DukaanX, you can safely ignore this email.</p>
                </body></html>
                """.formatted(ownerName, otp);
    }
}
