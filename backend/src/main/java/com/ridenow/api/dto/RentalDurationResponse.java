package com.ridenow.api.dto;

import java.math.BigDecimal;

public record RentalDurationResponse(BigDecimal hours, int startedHours) {
}
