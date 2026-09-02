package com.dukaanx.auth.service;

import com.dukaanx.auth.dto.*;
import com.dukaanx.auth.entity.User;
import com.dukaanx.auth.repository.TrustedDeviceRepository;
import com.dukaanx.auth.repository.UserRepository;
import com.dukaanx.auth.serviceimpl.AuthServiceImpl;
import com.dukaanx.common.enums.Role;
import com.dukaanx.common.exception.BusinessException;
import com.dukaanx.common.exception.DuplicateResourceException;
import com.dukaanx.notification.service.NotificationService;
import com.dukaanx.security.JwtTokenProvider;
import com.dukaanx.shop.entity.Shop;
import com.dukaanx.shop.repository.ShopRepository;
import com.dukaanx.subscription.service.SubscriptionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthService Unit Tests")
class AuthServiceTest {

    @Mock private AuthenticationManager authenticationManager;
    @Mock private UserRepository userRepository;
    @Mock private ShopRepository shopRepository;
    @Mock private TrustedDeviceRepository trustedDeviceRepository;
    @Mock private JwtTokenProvider jwtTokenProvider;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private NotificationService notificationService;
    @Mock private StringRedisTemplate redisTemplate;
    @Mock private ValueOperations<String, String> valueOperations;
    @Mock private SubscriptionService subscriptionService;

    @InjectMocks
    private AuthServiceImpl authService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(authService, "otpExpiryMinutes", 10);
        ReflectionTestUtils.setField(authService, "otpLength", 6);
        ReflectionTestUtils.setField(authService, "objectMapper", new ObjectMapper());
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    @Test
    @DisplayName("register - success stores pending registration and sends OTP, without creating the account")
    void register_success() {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("testshop");
        request.setEmail("test@example.com");
        request.setMobile("9876543210");
        request.setPassword("Test@1234");
        request.setShopName("Test Shop");
        request.setOwnerName("Test Owner");

        when(userRepository.existsByUsername("testshop")).thenReturn(false);
        when(userRepository.existsByEmail("test@example.com")).thenReturn(false);
        when(userRepository.existsByMobile("9876543210")).thenReturn(false);
        when(passwordEncoder.encode("Test@1234")).thenReturn("hashed_password");
        doNothing().when(valueOperations).set(anyString(), anyString(), anyLong(), any());

        RegisterInitiatedResponse response = authService.register(request);

        assertThat(response.getEmail()).isEqualTo("test@example.com");
        assertThat(response.getOtpExpiryMinutes()).isEqualTo(10);

        verify(userRepository, never()).save(any());
        verify(shopRepository, never()).save(any());
        verify(valueOperations).set(eq("pending_register:test@example.com"), anyString(), eq(10L), any());
        verify(notificationService).sendRegistrationOtpEmail(eq("test@example.com"), eq("Test Owner"), anyString());
    }

    @Test
    @DisplayName("verifyRegistrationOtp - success creates user and shop only after OTP matches")
    void verifyRegistrationOtp_success() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        String pendingJson = mapper.writeValueAsString(java.util.Map.of(
                "username", "testshop",
                "email", "test@example.com",
                "mobile", "9876543210",
                "passwordHash", "hashed_password",
                "shopName", "Test Shop",
                "ownerName", "Test Owner",
                "otp", "123456"));

        VerifyRegistrationOtpRequest request = new VerifyRegistrationOtpRequest();
        request.setEmail("test@example.com");
        request.setOtp("123456");

        when(valueOperations.get("pending_register:test@example.com")).thenReturn(pendingJson);
        when(userRepository.existsByUsername("testshop")).thenReturn(false);
        when(userRepository.existsByEmail("test@example.com")).thenReturn(false);
        when(userRepository.existsByMobile("9876543210")).thenReturn(false);

        User savedUser = User.builder()
                .id(UUID.randomUUID()).username("testshop")
                .email("test@example.com").mobile("9876543210")
                .password("hashed_password").role(Role.SHOP_OWNER)
                .enabled(true).build();
        when(userRepository.save(any(User.class))).thenReturn(savedUser);

        Shop savedShop = Shop.builder()
                .id(UUID.randomUUID()).user(savedUser)
                .shopName("Test Shop").ownerName("Test Owner")
                .mobile("9876543210").build();
        when(shopRepository.save(any(Shop.class))).thenReturn(savedShop);
        when(jwtTokenProvider.generateAccessToken(any())).thenReturn("access_token");
        when(jwtTokenProvider.generateRefreshToken(any())).thenReturn("refresh_token");
        when(jwtTokenProvider.getJwtExpiration()).thenReturn(86400000L);

        LoginResponse response = authService.verifyRegistrationOtp(request, "127.0.0.1", "test-agent");

        assertThat(response.getAccessToken()).isEqualTo("access_token");
        assertThat(response.getRefreshToken()).isEqualTo("refresh_token");
        assertThat(response.getUsername()).isEqualTo("testshop");
        assertThat(response.isRequiresDeviceVerification()).isFalse();

        verify(userRepository).save(any(User.class));
        verify(shopRepository).save(any(Shop.class));
        verify(redisTemplate).delete("pending_register:test@example.com");
        verify(notificationService).sendWelcomeEmail(anyString(), anyString());
    }

    @Test
    @DisplayName("verifyRegistrationOtp - throws when OTP does not match")
    void verifyRegistrationOtp_wrongOtp_throws() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        String pendingJson = mapper.writeValueAsString(java.util.Map.of(
                "username", "testshop",
                "email", "test@example.com",
                "mobile", "9876543210",
                "passwordHash", "hashed_password",
                "shopName", "Test Shop",
                "ownerName", "Test Owner",
                "otp", "123456"));

        VerifyRegistrationOtpRequest request = new VerifyRegistrationOtpRequest();
        request.setEmail("test@example.com");
        request.setOtp("000000");

        when(valueOperations.get("pending_register:test@example.com")).thenReturn(pendingJson);

        assertThatThrownBy(() -> authService.verifyRegistrationOtp(request, "127.0.0.1", "test-agent"))
                .isInstanceOf(com.dukaanx.common.exception.OtpException.class);

        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("register - throws when username already exists")
    void register_duplicateUsername_throws() {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("existing");
        request.setEmail("new@example.com");
        request.setMobile("9876543210");
        request.setPassword("Test@1234");
        request.setShopName("Shop");
        request.setOwnerName("Owner");

        when(userRepository.existsByUsername("existing")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("username");

        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("changePassword - throws when current password is wrong")
    void changePassword_wrongCurrentPassword_throws() {
        UUID userId = UUID.randomUUID();
        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setCurrentPassword("WrongPass@1");
        request.setNewPassword("NewPass@123");

        User user = User.builder().id(userId).password("hashed").build();
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("WrongPass@1", "hashed")).thenReturn(false);

        assertThatThrownBy(() -> authService.changePassword(request, userId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("incorrect");
    }

    @Test
    @DisplayName("changePassword - throws when new password is same as current")
    void changePassword_samePassword_throws() {
        UUID userId = UUID.randomUUID();
        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setCurrentPassword("Same@1234");
        request.setNewPassword("Same@1234");

        User user = User.builder().id(userId).password("hashed").build();
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Same@1234", "hashed")).thenReturn(true);

        assertThatThrownBy(() -> authService.changePassword(request, userId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("different");
    }

    @Test
    @DisplayName("getTrustedDevices - returns empty list when no devices")
    void getTrustedDevices_returnsEmpty() {
        UUID userId = UUID.randomUUID();
        when(trustedDeviceRepository.findByUserIdAndActiveTrue(userId)).thenReturn(java.util.List.of());

        var devices = authService.getTrustedDevices(userId);

        assertThat(devices).isEmpty();
    }
}
