package com.ridenow.api.dto;

public record AuthResponse(
    String accessToken,
    String tokenType,
    long expiresIn,
    CustomerResponse customer
) {
}
