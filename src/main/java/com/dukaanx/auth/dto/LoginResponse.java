package com.dukaanx.auth.dto;

import com.dukaanx.common.enums.Role;
import lombok.Builder;
import lombok.Getter;

import java.util.UUID;

@Getter
@Builder
public class LoginResponse {

    private final String accessToken;
    private final String refreshToken;
    private final String tokenType;
    private final long expiresIn;
    private final UUID userId;
    private final UUID shopId;
    private final String username;
    private final String email;
    private final Role role;
    private final boolean requiresDeviceVerification;
    private final String deviceVerificationToken;
}
