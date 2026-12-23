package com.tpsd.taskmanager.auth.dto;

import jakarta.validation.constraints.NotBlank;

/** Body of {@code POST /api/auth/login} (FR-2). */
public record LoginRequest(@NotBlank String username, @NotBlank String password) {
}
