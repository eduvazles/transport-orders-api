package com.transport.api.dto;

import com.transport.api.entity.OrderStatus;

import java.time.LocalDateTime;
import java.util.UUID;

public record OrderResponse(
        UUID id,
        OrderStatus status,
        String origin,
        String destination,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        DriverResponse driver,
        String documentPath,
        String imagePath
) {
}
