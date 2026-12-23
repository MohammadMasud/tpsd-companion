package com.tpsd.taskmanager.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tpsd.taskmanager.auth.dto.AuthResponse;
import com.tpsd.taskmanager.auth.dto.LoginRequest;
import com.tpsd.taskmanager.auth.dto.RegisterRequest;
import com.tpsd.taskmanager.common.error.ConflictException;
import com.tpsd.taskmanager.security.JwtService;
import com.tpsd.taskmanager.security.UserPrincipal;
import com.tpsd.taskmanager.support.TestClocks;
import com.tpsd.taskmanager.support.TestData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private JwtService jwtService;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository, passwordEncoder, authenticationManager, jwtService,
                TestClocks.FIXED);
    }

    @Test
    @DisplayName("FR-1, NFR-1: registering stores a BCrypt hash, never the raw password, and returns a token")
    void registerHashesPasswordAndIssuesToken() {
        when(userRepository.existsByUsername("alice")).thenReturn(false);
        when(passwordEncoder.encode("s3cret-pass")).thenReturn("$2a$10$hashed");
        when(userRepository.saveAndFlush(any(User.class))).thenReturn(TestData.user(7L, "alice"));
        when(jwtService.generateToken(any(UserPrincipal.class))).thenReturn("jwt");
        when(jwtService.getExpirationSeconds()).thenReturn(3600L);

        AuthResponse response = authService.register(new RegisterRequest("alice", "s3cret-pass"));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).saveAndFlush(saved.capture());
        assertThat(saved.getValue().getPasswordHash()).isEqualTo("$2a$10$hashed");
        assertThat(response).isEqualTo(new AuthResponse("jwt", "Bearer", 3600L, "alice"));
    }

    @Test
    @DisplayName("US-1: an existing username is a conflict")
    void registerDuplicateUsernameIsConflict() {
        when(userRepository.existsByUsername("alice")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(new RegisterRequest("alice", "s3cret-pass")))
                .isInstanceOf(ConflictException.class);
        verify(userRepository, never()).saveAndFlush(any());
    }

    @Test
    void concurrentDuplicateRegistrationIsConflict() {
        when(userRepository.existsByUsername("alice")).thenReturn(false);
        when(passwordEncoder.encode(any())).thenReturn("hash");
        when(userRepository.saveAndFlush(any(User.class))).thenThrow(new DataIntegrityViolationException("dup"));

        assertThatThrownBy(() -> authService.register(new RegisterRequest("alice", "s3cret-pass")))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    @DisplayName("US-2: valid credentials return a bearer token")
    void loginReturnsToken() {
        UserPrincipal principal = new UserPrincipal(7L, "alice", "hash");
        when(authenticationManager.authenticate(any()))
                .thenReturn(UsernamePasswordAuthenticationToken.authenticated(principal, null,
                        principal.getAuthorities()));
        when(jwtService.generateToken(principal)).thenReturn("jwt");
        when(jwtService.getExpirationSeconds()).thenReturn(3600L);

        AuthResponse response = authService.login(new LoginRequest("alice", "s3cret-pass"));

        assertThat(response.token()).isEqualTo("jwt");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.username()).isEqualTo("alice");
    }

    @Test
    @DisplayName("US-2: bad credentials propagate as an AuthenticationException (mapped to 401)")
    void loginWithBadCredentialsFails() {
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("bad"));

        assertThatThrownBy(() -> authService.login(new LoginRequest("alice", "wrong")))
                .isInstanceOf(BadCredentialsException.class);
    }
}
