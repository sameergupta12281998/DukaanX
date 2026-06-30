package com.dukaanx.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DeviceVerificationRequest {

    @NotBlank(message = "Device verification token is required")
    private String deviceVerificationToken;

    @NotBlank(message = "OTP is required")
    @Size(min = 6, max = 6, message = "OTP must be 6 digits")
    private String otp;

    private String deviceId;

    private String deviceName;
}
