package com.tpsd.taskmanager.auth.dto;

/**
 * Returned by register and login.
 *
 * @param expiresIn token lifetime in seconds
 */
public record AuthResponse(String token, String tokenType, long expiresIn, String username) {

    public static AuthResponse bearer(String token, long expiresIn, String username) {
        return new AuthResponse(token, "Bearer", expiresIn, username);
    }
}
