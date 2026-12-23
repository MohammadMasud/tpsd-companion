package com.tpsd.taskmanager.auth;

import com.tpsd.taskmanager.auth.dto.AuthResponse;
import com.tpsd.taskmanager.auth.dto.LoginRequest;
import com.tpsd.taskmanager.auth.dto.RegisterRequest;
import com.tpsd.taskmanager.common.error.ConflictException;
import com.tpsd.taskmanager.security.JwtService;
import com.tpsd.taskmanager.security.UserPrincipal;
import java.time.Clock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Registration and login (FR-1, FR-2). */
@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final Clock clock;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager, JwtService jwtService, Clock clock) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.clock = clock;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.username())) {
            throw new ConflictException("Username '%s' is already taken".formatted(request.username()));
        }
        User user;
        try {
            user = userRepository.saveAndFlush(
                    new User(request.username(), passwordEncoder.encode(request.password()), clock.instant()));
        } catch (DataIntegrityViolationException ex) {
            // Two concurrent registrations with the same name: the UNIQUE constraint is the final authority.
            throw new ConflictException("Username '%s' is already taken".formatted(request.username()));
        }
        log.info("Registered user id={}", user.getId());
        return issueToken(UserPrincipal.from(user));
    }

    /**
     * Authenticates through Spring Security's {@link AuthenticationManager} (BCrypt comparison included).
     * Bad credentials raise an {@code AuthenticationException}, which the global handler maps to 401.
     */
    public AuthResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(request.username(), request.password()));
        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        return issueToken(principal);
    }

    private AuthResponse issueToken(UserPrincipal principal) {
        String token = jwtService.generateToken(principal);
        return AuthResponse.bearer(token, jwtService.getExpirationSeconds(), principal.getUsername());
    }
}
