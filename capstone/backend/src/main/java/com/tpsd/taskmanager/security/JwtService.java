package com.tpsd.taskmanager.security;

import com.tpsd.taskmanager.config.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Service;

/**
 * Issues and verifies HS256-signed access tokens (FR-2).
 * <p>
 * Claims: {@code sub} = username, {@code uid} = user id, {@code iat}, {@code exp}.
 */
@Service
public class JwtService {

    static final String USER_ID_CLAIM = "uid";
    private static final int MIN_KEY_BYTES = 32; // 256 bits, required for HS256

    private final SecretKey key;
    private final Duration expiration;
    private final Clock clock;

    public JwtService(JwtProperties properties, Clock clock) {
        byte[] keyBytes = Decoders.BASE64.decode(properties.secret());
        if (keyBytes.length < MIN_KEY_BYTES) {
            throw new IllegalStateException(
                    "app.jwt.secret must be a base64-encoded key of at least 256 bits (32 bytes)");
        }
        this.key = Keys.hmacShaKeyFor(keyBytes);
        this.expiration = Duration.ofMinutes(properties.expirationMinutes());
        this.clock = clock;
    }

    public String generateToken(UserPrincipal principal) {
        Instant now = clock.instant();
        return Jwts.builder()
                .subject(principal.getUsername())
                .claim(USER_ID_CLAIM, principal.getId())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(expiration)))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    /**
     * Verifies the signature and expiry and rebuilds the principal.
     *
     * @throws JwtException if the token is malformed, tampered with, signed with another key or expired
     */
    public UserPrincipal parseToken(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(key)
                .clock(() -> Date.from(clock.instant()))
                .build()
                .parseSignedClaims(token)
                .getPayload();
        Long userId = claims.get(USER_ID_CLAIM, Long.class);
        String username = claims.getSubject();
        if (userId == null || username == null) {
            throw new JwtException("Token is missing required claims");
        }
        return UserPrincipal.fromToken(userId, username);
    }

    public long getExpirationSeconds() {
        return expiration.toSeconds();
    }
}
