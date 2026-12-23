package com.tpsd.taskmanager.auth;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tpsd.taskmanager.auth.dto.AuthResponse;
import com.tpsd.taskmanager.auth.dto.LoginRequest;
import com.tpsd.taskmanager.auth.dto.RegisterRequest;
import com.tpsd.taskmanager.common.error.ConflictException;
import com.tpsd.taskmanager.support.WebSecurityTestConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AuthController.class)
@Import(WebSecurityTestConfig.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockBean
    private AuthService authService;

    @Test
    @DisplayName("US-1: register is public and returns 201 with a token")
    void registerReturns201() throws Exception {
        when(authService.register(new RegisterRequest("alice", "s3cret-pass")))
                .thenReturn(AuthResponse.bearer("jwt", 3600, "alice"));

        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"alice\",\"password\":\"s3cret-pass\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").value("jwt"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(3600))
                .andExpect(jsonPath("$.username").value("alice"));
    }

    @Test
    @DisplayName("US-1: an existing username returns 409")
    void duplicateUsernameReturns409() throws Exception {
        when(authService.register(any())).thenThrow(new ConflictException("Username 'alice' is already taken"));

        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"alice\",\"password\":\"s3cret-pass\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"));
    }

    @Test
    @DisplayName("US-1: a password shorter than 8 characters returns 400 with fieldErrors.password")
    void shortPasswordReturns400() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"alice\",\"password\":\"short\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.password").exists())
                .andExpect(jsonPath("$.path").value("/api/auth/register"));
        verifyNoInteractions(authService);
    }

    @Test
    @DisplayName("FR-1: a username shorter than 3 characters returns 400 with fieldErrors.username")
    void shortUsernameReturns400() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"al\",\"password\":\"s3cret-pass\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.username").exists());
    }

    @Test
    @DisplayName("US-2: valid credentials return 200 with a token")
    void loginReturns200() throws Exception {
        when(authService.login(new LoginRequest("alice", "s3cret-pass")))
                .thenReturn(AuthResponse.bearer("jwt", 3600, "alice"));

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"alice\",\"password\":\"s3cret-pass\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt"));
    }

    @Test
    @DisplayName("US-2: invalid credentials return 401 without saying which part was wrong")
    void badCredentialsReturn401() throws Exception {
        when(authService.login(any())).thenThrow(new BadCredentialsException("Bad credentials"));

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"alice\",\"password\":\"wrong-pass\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Invalid username or password"));
    }
}
