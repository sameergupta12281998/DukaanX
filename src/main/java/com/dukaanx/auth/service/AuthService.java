package com.dukaanx.auth.service;

import com.dukaanx.auth.dto.*;

import java.util.List;
import java.util.UUID;

public interface AuthService {

    RegisterInitiatedResponse register(RegisterRequest request);

    LoginResponse verifyRegistrationOtp(VerifyRegistrationOtpRequest request, String ipAddress, String userAgent);

    LoginResponse login(LoginRequest request, String ipAddress, String userAgent);

    LoginResponse verifyDeviceOtp(DeviceVerificationRequest request, String ipAddress, String userAgent);

    LoginResponse refreshToken(RefreshTokenRequest request);

    void logout(String accessToken, UUID userId);

    void forgotPassword(ForgotPasswordRequest request);

    void resetPassword(ResetPasswordRequest request);

    void changePassword(ChangePasswordRequest request, UUID userId);

    void verifyEmail(VerifyEmailRequest request);

    void resendEmailVerification(UUID userId);

    List<TrustedDeviceResponse> getTrustedDevices(UUID userId);

    void removeDevice(UUID deviceId, UUID userId, UUID shopId);
}
