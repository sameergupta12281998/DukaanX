package com.dukaanx.auth.entity;

import com.dukaanx.common.audit.AuditableEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "trusted_devices", indexes = {
        @Index(name = "idx_trusted_devices_user_id", columnList = "user_id"),
        @Index(name = "idx_trusted_devices_device_id", columnList = "device_id")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TrustedDevice extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "shop_id", nullable = false)
    private UUID shopId;

    @Column(name = "device_id", nullable = false, length = 100)
    private String deviceId;

    @Column(name = "device_name", length = 200)
    private String deviceName;

    @Column(name = "operating_system", length = 100)
    private String operatingSystem;

    @Column(name = "browser", length = 100)
    private String browser;

    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    @Column(name = "last_login_at")
    private Instant lastLoginAt;

    @Column(name = "trusted", nullable = false)
    private boolean trusted = false;

    @Column(name = "active", nullable = false)
    private boolean active = true;
}
