package com.transport.api.dto;

import java.util.UUID;

public record DriverResponse(
        UUID id,
        String name,
        String licenseNumber,
        boolean active
) {
}
