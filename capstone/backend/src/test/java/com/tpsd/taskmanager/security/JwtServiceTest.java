package com.tpsd.taskmanager.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tpsd.taskmanager.config.JwtProperties;
import com.tpsd.taskmanager.support.TestClocks;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.security.SignatureException;
import java.time.Clock;
import java.time.Duration;
import java.time.ZoneOffset;
import java.util.Base64;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String SECRET = Base64.getEncoder()
            .encodeToString("unit-test-secret-that-is-at-least-32-bytes".getBytes());
    private static final String OTHER_SECRET = Base64.getEncoder()
            .encodeToString("another-secret-that-is-also-32-bytes-long".getBytes());

    private final UserPrincipal alice = UserPrincipal.fromToken(42L, "alice");

    private JwtService service(String secret, Clock clock) {
        return new JwtService(new JwtProperties(secret, 60), clock);
    }

    @Test
    @DisplayName("FR-2: a generated token round-trips to the same user id and username")
    void generatedTokenCanBeParsed() {
        JwtService jwt = service(SECRET, TestClocks.FIXED);

        UserPrincipal parsed = jwt.parseToken(jwt.generateToken(alice));

        assertThat(parsed.getId()).isEqualTo(42L);
        assertThat(parsed.getUsername()).isEqualTo("alice");
        assertThat(parsed.getPassword()).isNull();
    }

    @Test
    @DisplayName("FR-2: expiresIn defaults to 60 minutes, in seconds")
    void expirationIsReportedInSeconds() {
        assertThat(service(SECRET, TestClocks.FIXED).getExpirationSeconds()).isEqualTo(3600);
    }

    @Test
    void expiredTokenIsRejected() {
        String token = service(SECRET, TestClocks.FIXED).generateToken(alice);
        Clock twoHoursLater = Clock.fixed(TestClocks.NOW.plus(Duration.ofHours(2)), ZoneOffset.UTC);

        assertThatThrownBy(() -> service(SECRET, twoHoursLater).parseToken(token))
                .isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    void tokenSignedWithAnotherKeyIsRejected() {
        String token = service(OTHER_SECRET, TestClocks.FIXED).generateToken(alice);

        assertThatThrownBy(() -> service(SECRET, TestClocks.FIXED).parseToken(token))
                .isInstanceOf(SignatureException.class);
    }

    @Test
    void tamperedTokenIsRejected() {
        JwtService jwt = service(SECRET, TestClocks.FIXED);
        String token = jwt.generateToken(alice);
        String[] parts = token.split("\\.");
        String forgedPayload = Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"sub\":\"mallory\",\"uid\":1,\"exp\":9999999999}".getBytes());
        String tampered = parts[0] + "." + forgedPayload + "." + parts[2];

        assertThatThrownBy(() -> jwt.parseToken(tampered)).isInstanceOf(JwtException.class);
    }

    @Test
    void garbageIsRejected() {
        assertThatThrownBy(() -> service(SECRET, TestClocks.FIXED).parseToken("not-a-jwt"))
                .isInstanceOf(JwtException.class);
    }

    @Test
    @DisplayName("NFR-1: a secret shorter than 256 bits fails fast at startup")
    void shortSecretIsRejectedAtConstruction() {
        String shortSecret = Base64.getEncoder().encodeToString("too-short".getBytes());

        assertThatThrownBy(() -> service(shortSecret, TestClocks.FIXED))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("256 bits");
    }
}
