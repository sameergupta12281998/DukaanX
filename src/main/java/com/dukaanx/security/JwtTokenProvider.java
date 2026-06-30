package com.dukaanx.security;

import com.dukaanx.common.constants.AppConstants;
import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtTokenProvider {

    @Value("${app.jwt.secret}")
    private String jwtSecret;

    @Value("${app.jwt.expiration}")
    private long jwtExpiration;

    @Value("${app.jwt.refresh-expiration}")
    private long refreshExpiration;

    private SecretKey secretKey;

    private final StringRedisTemplate redisTemplate;

    @PostConstruct
    public void init() {
        byte[] keyBytes = Decoders.BASE64.decode(
                java.util.Base64.getEncoder().encodeToString(jwtSecret.getBytes()));
        this.secretKey = Keys.hmacShaKeyFor(keyBytes);
    }

    public String generateAccessToken(UserPrincipal userPrincipal) {
        return buildToken(userPrincipal.getId().toString(), userPrincipal.getUsername(),
                userPrincipal.getRole().name(),
                userPrincipal.getShopId() != null ? userPrincipal.getShopId().toString() : null,
                jwtExpiration);
    }

    public String generateRefreshToken(UserPrincipal userPrincipal) {
        String token = buildToken(userPrincipal.getId().toString(), userPrincipal.getUsername(),
                userPrincipal.getRole().name(), null, refreshExpiration);
        String cacheKey = AppConstants.REFRESH_TOKEN_CACHE_PREFIX + userPrincipal.getId();
        redisTemplate.opsForValue().set(cacheKey, token, refreshExpiration, TimeUnit.MILLISECONDS);
        return token;
    }

    private String buildToken(String userId, String username, String role, String shopId, long expiration) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + expiration);

        JwtBuilder builder = Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject(userId)
                .claim("username", username)
                .claim("role", role)
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(secretKey);

        if (shopId != null) {
            builder.claim("shopId", shopId);
        }

        return builder.compact();
    }

    public Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public String extractUserId(String token) {
        return extractAllClaims(token).getSubject();
    }

    public String extractUsername(String token) {
        return extractAllClaims(token).get("username", String.class);
    }

    public String extractRole(String token) {
        return extractAllClaims(token).get("role", String.class);
    }

    public String extractShopId(String token) {
        return extractAllClaims(token).get("shopId", String.class);
    }

    public boolean validateToken(String token) {
        try {
            Jwts.parser().verifyWith(secretKey).build().parseSignedClaims(token);
            return !isTokenBlacklisted(token);
        } catch (ExpiredJwtException ex) {
            log.debug("JWT token is expired");
        } catch (UnsupportedJwtException ex) {
            log.warn("JWT token is unsupported");
        } catch (MalformedJwtException ex) {
            log.warn("JWT token is malformed");
        } catch (SecurityException ex) {
            log.warn("JWT signature validation failed");
        } catch (IllegalArgumentException ex) {
            log.warn("JWT claims string is empty");
        }
        return false;
    }

    public void blacklistToken(String token) {
        try {
            Claims claims = extractAllClaims(token);
            long expirationTime = claims.getExpiration().getTime() - System.currentTimeMillis();
            if (expirationTime > 0) {
                String cacheKey = AppConstants.BLACKLISTED_TOKEN_CACHE_PREFIX + token.hashCode();
                redisTemplate.opsForValue().set(cacheKey, "blacklisted", expirationTime, TimeUnit.MILLISECONDS);
            }
        } catch (Exception ex) {
            log.warn("Failed to blacklist token: {}", ex.getMessage());
        }
    }

    public void invalidateRefreshToken(String userId) {
        String cacheKey = AppConstants.REFRESH_TOKEN_CACHE_PREFIX + userId;
        redisTemplate.delete(cacheKey);
    }

    private boolean isTokenBlacklisted(String token) {
        String cacheKey = AppConstants.BLACKLISTED_TOKEN_CACHE_PREFIX + token.hashCode();
        return Boolean.TRUE.equals(redisTemplate.hasKey(cacheKey));
    }

    public long getJwtExpiration() {
        return jwtExpiration;
    }

    public long getRefreshExpiration() {
        return refreshExpiration;
    }
}
