package com.ridenow.api.dto;

public record PaymentVerificationResponse(
    String bookingId,
    String paymentStatus,
    String bookingStatus,
    String nextStep
) {
}
