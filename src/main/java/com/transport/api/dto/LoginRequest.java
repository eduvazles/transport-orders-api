package com.transport.api.dto;

import javax.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "El usuario es obligatorio")
        String username,
        @NotBlank(message = "La contrasena es obligatoria")
        String password
) {
}
