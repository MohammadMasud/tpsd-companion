package com.tpsd.taskmanager.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * JWT settings, bound from {@code app.jwt.*} (env: {@code APP_JWT_SECRET}, {@code APP_JWT_EXPIRATION_MINUTES}).
 *
 * @param secret            base64-encoded HMAC key, at least 256 bits once decoded
 * @param expirationMinutes lifetime of an access token
 */
@Validated
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(@NotBlank String secret, @Min(1) long expirationMinutes) {
}
