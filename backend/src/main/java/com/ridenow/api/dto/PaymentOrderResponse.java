package com.ridenow.api.dto;

public record PaymentOrderResponse(
    String bookingId,
    String providerOrderId,
    String providerKeyId,
    long amountMinor,
    String currency,
    String paymentStatus
) {
}
