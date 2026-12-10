package com.transport.api.dto;

import javax.validation.constraints.NotBlank;

public record CreateOrderRequest(
        @NotBlank(message = "El origen es obligatorio")
        String origin,
        @NotBlank(message = "El destino es obligatorio")
        String destination
) {
}
