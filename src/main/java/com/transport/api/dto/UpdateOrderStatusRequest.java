package com.transport.api.dto;

import com.transport.api.entity.OrderStatus;

import javax.validation.constraints.NotNull;

public record UpdateOrderStatusRequest(
        @NotNull(message = "El estado es obligatorio")
        OrderStatus status
) {
}
