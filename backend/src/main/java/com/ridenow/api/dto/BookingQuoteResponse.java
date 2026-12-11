package com.ridenow.api.dto;

import java.math.BigDecimal;

public record BookingQuoteResponse(
    String vehicleId,
    String pickupLocation,
    RentalDurationResponse rentalDuration,
    BigDecimal hourlyAmount,
    BigDecimal dailyCapAmount,
    BigDecimal rentalAmount,
    BigDecimal depositAmount,
    String currency
) {
}
