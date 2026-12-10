package com.transport.api.dto;

import javax.validation.constraints.NotNull;
import java.util.UUID;

public record AssignDriverRequest(
        @NotNull(message = "El driverId es obligatorio")
        UUID driverId
) {
}
