package com.dukaanx.auth.serviceimpl;

import com.dukaanx.auth.dto.*;
import com.dukaanx.auth.entity.TrustedDevice;
import com.dukaanx.auth.entity.User;
import com.dukaanx.auth.repository.TrustedDeviceRepository;
import com.dukaanx.auth.repository.UserRepository;
import com.dukaanx.auth.service.AuthService;
import com.dukaanx.common.constants.AppConstants;
import com.dukaanx.common.enums.Role;
import com.dukaanx.common.exception.*;
import com.dukaanx.common.util.OtpGenerator;
import com.dukaanx.notification.service.NotificationService;
import com.dukaanx.security.JwtTokenProvider;
import com.dukaanx.security.UserPrincipal;
import com.dukaanx.shop.entity.Shop;
import com.dukaanx.shop.repository.ShopRepository;
import com.dukaanx.subscription.service.SubscriptionService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.transaction.annotation.Transactional;
import ua_parser.Client;
import ua_parser.Parser;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final ShopRepository shopRepository;
    private final TrustedDeviceRepository trustedDeviceRepository;
    private final JwtTokenProvider jwtTokenProvider;
    private final PasswordEncoder passwordEncoder;
    private final NotificationService notificationService;
    private final StringRedisTemplate redisTemplate;
    private final SubscriptionService subscriptionService;
    private final ObjectMapper objectMapper;

    @Value("${app.otp.expiry-minutes}")
    private int otpExpiryMinutes;

    @Value("${app.otp.length}")
    private int otpLength;

    private static final String DEVICE_VERIFY_TOKEN_PREFIX = "device_verify:";
    private static final String EMAIL_VERIFY_TOKEN_PREFIX = "email_verify:";

    @Override
    public RegisterInitiatedResponse register(RegisterRequest request) {
        String email = request.getEmail().trim().toLowerCase();

        if (userRepository.existsByUsername(request.getUsername())) {
            throw new DuplicateResourceException("User", "username", request.getUsername());
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("User", "email", request.getEmail());
        }
        if (userRepository.existsByMobile(request.getMobile())) {
            throw new DuplicateResourceException("User", "mobile", request.getMobile());
        }

        String otp = OtpGenerator.generate(otpLength);
        PendingRegistration pending = PendingRegistration.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .mobile(request.getMobile())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .shopName(request.getShopName())
                .ownerName(request.getOwnerName())
                .otp(otp)
                .build();

        String cacheKey = AppConstants.PENDING_REGISTRATION_PREFIX + email;
        redisTemplate.opsForValue().set(cacheKey, writePendingRegistration(pending),
                otpExpiryMinutes, TimeUnit.MINUTES);

        notificationService.sendRegistrationOtpEmail(request.getEmail(), request.getOwnerName(), otp);

        log.info("Registration OTP sent for pending account: {} ({})", request.getUsername(), email);

        return RegisterInitiatedResponse.builder()
                .email(request.getEmail())
                .otpExpiryMinutes(otpExpiryMinutes)
                .build();
    }

    @Override
    @Transactional
    public LoginResponse verifyRegistrationOtp(VerifyRegistrationOtpRequest request, String ipAddress, String userAgent) {
        String email = request.getEmail().trim().toLowerCase();
        String cacheKey = AppConstants.PENDING_REGISTRATION_PREFIX + email;
        String cacheValue = redisTemplate.opsForValue().get(cacheKey);

        if (cacheValue == null) {
            throw new OtpException("Registration OTP expired. Please register again.", "OTP_EXPIRED");
        }

        PendingRegistration pending = readPendingRegistration(cacheValue);

        if (!pending.getOtp().equals(request.getOtp())) {
            throw new OtpException("Invalid OTP. Please try again.", "OTP_MISMATCH");
        }

        if (userRepository.existsByUsername(pending.getUsername())) {
            throw new DuplicateResourceException("User", "username", pending.getUsername());
        }
        if (userRepository.existsByEmail(pending.getEmail())) {
            throw new DuplicateResourceException("User", "email", pending.getEmail());
        }
        if (userRepository.existsByMobile(pending.getMobile())) {
            throw new DuplicateResourceException("User", "mobile", pending.getMobile());
        }

        User user;
        Shop shop;
        try {
            user = User.builder()
                    .username(pending.getUsername())
                    .email(pending.getEmail())
                    .mobile(pending.getMobile())
                    .password(pending.getPasswordHash())
                    .role(Role.SHOP_OWNER)
                    .enabled(true)
                    .emailVerified(true)
                    .mobileVerified(false)
                    .build();
            user = userRepository.save(user);

            shop = Shop.builder()
                    .user(user)
                    .shopName(pending.getShopName())
                    .ownerName(pending.getOwnerName())
                    .mobile(pending.getMobile())
                    .email(pending.getEmail())
                    .status("ACTIVE")
                    .build();
            shop = shopRepository.save(shop);
        } catch (DataIntegrityViolationException ex) {
            throw new DuplicateResourceException("User", "username or email or mobile", pending.getUsername());
        }
        subscriptionService.createTrialSubscription(shop.getId());

        redisTemplate.delete(cacheKey);

        String deviceId = resolveDeviceId(null, userAgent);
        Parser parser = new Parser();
        Client client = parser.parse(userAgent != null ? userAgent : "");
        TrustedDevice trustedDevice = TrustedDevice.builder()
                .user(user)
                .shopId(shop.getId())
                .deviceId(deviceId)
                .deviceName(client.device.family != null ? client.device.family : "Unknown Device")
                .operatingSystem(client.os.family != null ? client.os.family : "Unknown")
                .browser(client.userAgent.family != null ? client.userAgent.family : "Unknown")
                .ipAddress(ipAddress)
                .lastLoginAt(Instant.now())
                .trusted(true)
                .active(true)
                .build();
        trustedDeviceRepository.save(trustedDevice);

        UserPrincipal principal = buildPrincipal(user, shop.getId());
        String accessToken = jwtTokenProvider.generateAccessToken(principal);
        String refreshToken = jwtTokenProvider.generateRefreshToken(principal);

        notificationService.sendWelcomeEmail(user.getEmail(), pending.getOwnerName());

        log.info("New shop owner registered: {} (shop: {}, device: {})", user.getUsername(), shop.getId(), deviceId);

        return buildLoginResponse(accessToken, refreshToken, user, shop.getId(), false, null);
    }

    @Override
    @Transactional
    public LoginResponse login(LoginRequest request, String ipAddress, String userAgent) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword()));

        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", principal.getId()));

        Shop shop = shopRepository.findByUserId(user.getId())
                .orElse(null);
        UUID shopId = shop != null ? shop.getId() : null;

        String deviceId = resolveDeviceId(request.getDeviceId(), userAgent);

        if (principal.getRole() == Role.SHOP_OWNER && shopId != null) {
            boolean isTrusted = trustedDeviceRepository
                    .existsByUserIdAndDeviceIdAndTrustedTrueAndActiveTrue(user.getId(), deviceId);

            if (!isTrusted) {
                String otp = OtpGenerator.generate(otpLength);
                String verifyToken = UUID.randomUUID().toString();
                String cacheKey = DEVICE_VERIFY_TOKEN_PREFIX + verifyToken;

                redisTemplate.opsForValue().set(cacheKey,
                        user.getId() + ":" + shopId + ":" + deviceId + ":" + otp,
                        otpExpiryMinutes, TimeUnit.MINUTES);

                notificationService.sendLoginOtp(user.getMobile(), otp);
                if (StringUtils.hasText(user.getEmail())) {
                    notificationService.sendLoginOtpEmail(user.getEmail(), user.getUsername(), otp);
                }
                log.info("Device verification OTP sent for user: {}, device: {}", user.getUsername(), deviceId);

                return LoginResponse.builder()
                        .requiresDeviceVerification(true)
                        .deviceVerificationToken(verifyToken)
                        .tokenType("Bearer")
                        .expiresIn(0)
                        .build();
            }

            trustedDeviceRepository.findByUserIdAndDeviceIdAndActiveTrue(user.getId(), deviceId)
                    .ifPresent(device -> {
                        device.setLastLoginAt(Instant.now());
                        device.setIpAddress(ipAddress);
                        trustedDeviceRepository.save(device);
                    });
        }

        user.setLastLoginAt(Instant.now());
        userRepository.save(user);

        UserPrincipal fullPrincipal = buildPrincipal(user, shopId);
        String accessToken = jwtTokenProvider.generateAccessToken(fullPrincipal);
        String refreshToken = jwtTokenProvider.generateRefreshToken(fullPrincipal);

        log.info("User logged in: {} from IP: {}", user.getUsername(), ipAddress);
        return buildLoginResponse(accessToken, refreshToken, user, shopId, false, null);
    }

    @Override
    @Transactional
    public LoginResponse verifyDeviceOtp(DeviceVerificationRequest request,
                                          String ipAddress, String userAgent) {
        String cacheKey = DEVICE_VERIFY_TOKEN_PREFIX + request.getDeviceVerificationToken();
        String cacheValue = redisTemplate.opsForValue().get(cacheKey);

        if (cacheValue == null) {
            throw new OtpException("Device verification token expired or invalid", "OTP_EXPIRED");
        }

        String[] parts = cacheValue.split(":");
        if (parts.length < 4) {
            throw new OtpException("Invalid device verification data", "OTP_INVALID");
        }

        UUID userId = UUID.fromString(parts[0]);
        UUID shopId = UUID.fromString(parts[1]);
        String deviceId = parts[2];
        String storedOtp = parts[3];

        if (!storedOtp.equals(request.getOtp())) {
            throw new OtpException("Invalid OTP. Please try again.", "OTP_MISMATCH");
        }

        redisTemplate.delete(cacheKey);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        Parser parser = new Parser();
        Client client = parser.parse(userAgent != null ? userAgent : "");

        String resolvedDeviceId = request.getDeviceId() != null ? request.getDeviceId() : deviceId;
        String deviceName = request.getDeviceName() != null
                ? request.getDeviceName()
                : (client.device.family != null ? client.device.family : "Unknown Device");
        String os = client.os.family != null ? client.os.family : "Unknown";
        String browser = client.userAgent.family != null ? client.userAgent.family : "Unknown";

        TrustedDevice trustedDevice = TrustedDevice.builder()
                .user(user)
                .shopId(shopId)
                .deviceId(resolvedDeviceId)
                .deviceName(deviceName)
                .operatingSystem(os)
                .browser(browser)
                .ipAddress(ipAddress)
                .lastLoginAt(Instant.now())
                .trusted(true)
                .active(true)
                .build();
        trustedDeviceRepository.save(trustedDevice);

        user.setLastLoginAt(Instant.now());
        userRepository.save(user);

        UserPrincipal principal = buildPrincipal(user, shopId);
        String accessToken = jwtTokenProvider.generateAccessToken(principal);
        String refreshToken = jwtTokenProvider.generateRefreshToken(principal);

        log.info("Device verified and trusted for user: {}, device: {}", user.getUsername(), resolvedDeviceId);
        return buildLoginResponse(accessToken, refreshToken, user, shopId, false, null);
    }

    @Override
    public LoginResponse refreshToken(RefreshTokenRequest request) {
        String token = request.getRefreshToken();

        if (!jwtTokenProvider.validateToken(token)) {
            throw new UnauthorizedException("Invalid or expired refresh token", "INVALID_REFRESH_TOKEN");
        }

        String userId = jwtTokenProvider.extractUserId(token);
        String cachedToken = redisTemplate.opsForValue()
                .get(AppConstants.REFRESH_TOKEN_CACHE_PREFIX + userId);

        if (!token.equals(cachedToken)) {
            throw new UnauthorizedException("Refresh token has been revoked", "REVOKED_REFRESH_TOKEN");
        }

        User user = userRepository.findById(UUID.fromString(userId))
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        Shop shop = shopRepository.findByUserId(user.getId()).orElse(null);
        UUID shopId = shop != null ? shop.getId() : null;

        UserPrincipal principal = buildPrincipal(user, shopId);
        String newAccessToken = jwtTokenProvider.generateAccessToken(principal);
        String newRefreshToken = jwtTokenProvider.generateRefreshToken(principal);

        return buildLoginResponse(newAccessToken, newRefreshToken, user, shopId, false, null);
    }

    @Override
    public void logout(String accessToken, UUID userId) {
        jwtTokenProvider.blacklistToken(accessToken);
        jwtTokenProvider.invalidateRefreshToken(userId.toString());
        log.info("User logged out: {}", userId);
    }

    @Override
    public void forgotPassword(ForgotPasswordRequest request) {
        User user = userRepository.findByMobile(request.getMobile())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No account found with mobile: " + request.getMobile()));

        String otp = OtpGenerator.generate(otpLength);
        String cacheKey = AppConstants.OTP_CACHE_PREFIX + "forgot:" + request.getMobile();
        redisTemplate.opsForValue().set(cacheKey, otp, otpExpiryMinutes, TimeUnit.MINUTES);

        notificationService.sendForgotPasswordOtp(request.getMobile(), otp);

        if (user.getEmail() != null && user.isEmailVerified()) {
            notificationService.sendPasswordResetEmail(user.getEmail(),
                    user.getUsername(), otp);
        }

        log.info("Forgot password OTP sent to mobile: {}", request.getMobile());
    }

    @Override
    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        String cacheKey = AppConstants.OTP_CACHE_PREFIX + "forgot:" + request.getMobile();
        String storedOtp = redisTemplate.opsForValue().get(cacheKey);

        if (storedOtp == null) {
            throw new OtpException("OTP has expired. Please request a new one.", "OTP_EXPIRED");
        }
        if (!storedOtp.equals(request.getOtp())) {
            throw new OtpException("Invalid OTP. Please try again.", "OTP_MISMATCH");
        }

        User user = userRepository.findByMobile(request.getMobile())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No account found with mobile: " + request.getMobile()));

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setPasswordChangedAt(Instant.now());
        userRepository.save(user);

        redisTemplate.delete(cacheKey);
        jwtTokenProvider.invalidateRefreshToken(user.getId().toString());

        log.info("Password reset for user: {}", user.getUsername());
    }

    @Override
    @Transactional
    public void changePassword(ChangePasswordRequest request, UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw new BusinessException("Current password is incorrect", "WRONG_PASSWORD");
        }
        if (passwordEncoder.matches(request.getNewPassword(), user.getPassword())) {
            throw new BusinessException("New password must be different from current password", "SAME_PASSWORD");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setPasswordChangedAt(Instant.now());
        userRepository.save(user);

        jwtTokenProvider.invalidateRefreshToken(userId.toString());
        log.info("Password changed for user: {}", user.getUsername());
    }

    @Override
    @Transactional
    public void verifyEmail(VerifyEmailRequest request) {
        String cacheKey = EMAIL_VERIFY_TOKEN_PREFIX + request.getToken();
        String userId = redisTemplate.opsForValue().get(cacheKey);

        if (userId == null) {
            throw new BusinessException("Email verification link has expired", "TOKEN_EXPIRED");
        }

        User user = userRepository.findById(UUID.fromString(userId))
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        user.setEmailVerified(true);
        userRepository.save(user);
        redisTemplate.delete(cacheKey);

        log.info("Email verified for user: {}", user.getUsername());
    }

    @Override
    public void resendEmailVerification(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        if (user.isEmailVerified()) {
            throw new BusinessException("Email is already verified", "EMAIL_ALREADY_VERIFIED");
        }
        sendEmailVerification(user);
    }

    @Override
    public List<TrustedDeviceResponse> getTrustedDevices(UUID userId) {
        return trustedDeviceRepository.findByUserIdAndActiveTrue(userId).stream()
                .map(this::mapToDeviceResponse)
                .toList();
    }

    @Override
    @Transactional
    public void removeDevice(UUID deviceId, UUID userId, UUID shopId) {
        TrustedDevice device = trustedDeviceRepository.findById(deviceId)
                .orElseThrow(() -> new ResourceNotFoundException("Device", "id", deviceId));

        if (!device.getUser().getId().equals(userId)) {
            throw new ForbiddenException("You cannot remove this device");
        }

        int updated = trustedDeviceRepository.deactivateDevice(deviceId, shopId);
        if (updated == 0) {
            throw new ResourceNotFoundException("Device", "id", deviceId);
        }
        log.info("Device removed: {} by user: {}", deviceId, userId);
    }

    private String writePendingRegistration(PendingRegistration pending) {
        try {
            return objectMapper.writeValueAsString(pending);
        } catch (JsonProcessingException ex) {
            throw new BusinessException("Failed to process registration", "REGISTRATION_SERIALIZATION_ERROR");
        }
    }

    private PendingRegistration readPendingRegistration(String value) {
        try {
            return objectMapper.readValue(value, PendingRegistration.class);
        } catch (JsonProcessingException ex) {
            throw new OtpException("Registration OTP expired. Please register again.", "OTP_EXPIRED");
        }
    }

    private void sendEmailVerification(User user) {
        String token = UUID.randomUUID().toString();
        String cacheKey = EMAIL_VERIFY_TOKEN_PREFIX + token;
        redisTemplate.opsForValue().set(cacheKey, user.getId().toString(), 24, TimeUnit.HOURS);
        notificationService.sendEmailVerification(user.getEmail(), user.getUsername(), token);
    }

    private String resolveDeviceId(String providedDeviceId, String userAgent) {
        if (providedDeviceId != null && !providedDeviceId.isBlank()) {
            return providedDeviceId;
        }
        return UUID.nameUUIDFromBytes(
                (userAgent != null ? userAgent : "unknown").getBytes()).toString();
    }

    private UserPrincipal buildPrincipal(User user, UUID shopId) {
        if (shopId != null) {
            Shop shop = new Shop();
            shop.setId(shopId);
            user.setShop(shop);
        }
        return UserPrincipal.create(user);
    }

    private LoginResponse buildLoginResponse(String accessToken, String refreshToken,
                                              User user, UUID shopId,
                                              boolean requiresDeviceVerification,
                                              String deviceVerificationToken) {
        return LoginResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(jwtTokenProvider.getJwtExpiration() / 1000)
                .userId(user.getId())
                .shopId(shopId)
                .username(user.getUsername())
                .email(user.getEmail())
                .role(user.getRole())
                .requiresDeviceVerification(requiresDeviceVerification)
                .deviceVerificationToken(deviceVerificationToken)
                .build();
    }

    private TrustedDeviceResponse mapToDeviceResponse(TrustedDevice device) {
        return TrustedDeviceResponse.builder()
                .id(device.getId())
                .deviceId(device.getDeviceId())
                .deviceName(device.getDeviceName())
                .operatingSystem(device.getOperatingSystem())
                .browser(device.getBrowser())
                .ipAddress(device.getIpAddress())
                .lastLoginAt(device.getLastLoginAt())
                .createdAt(device.getCreatedAt())
                .active(device.isActive())
                .build();
    }
}
