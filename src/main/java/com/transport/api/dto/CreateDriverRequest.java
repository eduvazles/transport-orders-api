package com.transport.api.dto;

import javax.validation.constraints.NotBlank;

public record CreateDriverRequest(
        @NotBlank(message = "El nombre es obligatorio")
        String name,
        @NotBlank(message = "El numero de licencia es obligatorio")
        String licenseNumber,
        Boolean active
) {
}
