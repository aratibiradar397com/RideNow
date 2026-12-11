package com.ridenow.api.dto;

import java.time.Instant;
import java.util.Set;

public record CustomerResponse(
    String customerId,
    String fullName,
    String email,
    String phoneNumber,
    String accountStatus,
    Instant registrationDate,
    Set<String> roles
) {
}
