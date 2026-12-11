package com.ridenow.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record BookingStatusUpdateRequest(
    @NotBlank @Pattern(regexp = "CONFIRMED|COMPLETED|CANCELLED") String bookingStatus
) {
}
