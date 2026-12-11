package com.ridenow.api.dto;

import java.time.OffsetDateTime;

public record AvailabilityResponse(
    String vehicleId,
    boolean available,
    String availabilityStatus,
    String pickupLocation,
    OffsetDateTime pickupDateTime,
    OffsetDateTime returnDateTime
) {
}
