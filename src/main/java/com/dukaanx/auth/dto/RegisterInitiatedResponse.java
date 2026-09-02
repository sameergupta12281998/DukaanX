package com.dukaanx.auth.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class RegisterInitiatedResponse {
    private String email;
    private int otpExpiryMinutes;
}
