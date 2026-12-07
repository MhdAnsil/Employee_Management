package com.telious.worksphere.dto;

import jakarta.validation.constraints.NotBlank;

/** Request body for {@code POST /api/auth/login} (REST / JWT authentication). */
public record ApiLoginRequest(
        @NotBlank String username,
        @NotBlank String password
) {
}
