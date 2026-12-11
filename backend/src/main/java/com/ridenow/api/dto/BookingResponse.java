package com.ridenow.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;

public record BookingResponse(
    String bookingId,
    String customerId,
    String vehicleId,
    String vehicleName,
    String pickupLocation,
    OffsetDateTime pickupDateTime,
    OffsetDateTime returnDateTime,
    RentalDurationResponse rentalDuration,
    BigDecimal rentalAmount,
    BigDecimal depositAmount,
    String paymentStatus,
    String bookingStatus,
    Instant createdAt
) {
}
