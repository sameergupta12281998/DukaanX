package com.dukaanx.auth.serviceimpl;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
class PendingRegistration {
    private String username;
    private String email;
    private String mobile;
    private String passwordHash;
    private String shopName;
    private String ownerName;
    private String otp;
}
