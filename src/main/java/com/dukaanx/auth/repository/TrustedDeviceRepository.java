package com.dukaanx.auth.repository;

import com.dukaanx.auth.entity.TrustedDevice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TrustedDeviceRepository extends JpaRepository<TrustedDevice, UUID> {

    Optional<TrustedDevice> findByUserIdAndDeviceIdAndActiveTrue(UUID userId, String deviceId);

    List<TrustedDevice> findByUserIdAndActiveTrue(UUID userId);

    boolean existsByUserIdAndDeviceIdAndTrustedTrueAndActiveTrue(UUID userId, String deviceId);

    @Modifying
    @Query("UPDATE TrustedDevice td SET td.active = false WHERE td.id = :id AND td.shopId = :shopId")
    int deactivateDevice(@Param("id") UUID id, @Param("shopId") UUID shopId);
}
