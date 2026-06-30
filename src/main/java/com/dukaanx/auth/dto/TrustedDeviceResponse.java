package com.dukaanx.auth.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
public class TrustedDeviceResponse {

    private final UUID id;
    private final String deviceId;
    private final String deviceName;
    private final String operatingSystem;
    private final String browser;
    private final String ipAddress;
    private final Instant lastLoginAt;
    private final Instant createdAt;
    private final boolean active;
}
