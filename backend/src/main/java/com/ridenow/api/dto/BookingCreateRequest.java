package com.ridenow.api.dto;

import java.time.OffsetDateTime;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BookingCreateRequest(
    @NotBlank @Size(max = 32) String vehicleId,
    @NotBlank @Size(max = 120) String pickupLocation,
    @NotNull OffsetDateTime pickupDateTime,
    @NotNull OffsetDateTime returnDateTime
) {
}
