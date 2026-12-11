package com.ridenow.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record VehicleSpecificationRequest(
    @NotBlank @Size(max = 120) String name,
    @NotBlank @Size(max = 255) String value
) {
}
