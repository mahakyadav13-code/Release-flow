package com.miniarm.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Type-safe binding for {@code releaseflow.jwt.*} properties.
 * Registered via {@link com.miniarm.config.AppConfig @EnableConfigurationProperties}.
 */
@ConfigurationProperties(prefix = "releaseflow.jwt")
public record JwtProperties(
        String secret,
        long accessTokenExpirationMs,
        long refreshTokenExpirationMs,
        String issuer
) {}
