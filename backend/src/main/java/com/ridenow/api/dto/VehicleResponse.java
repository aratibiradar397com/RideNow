package com.ridenow.api.dto;

import java.math.BigDecimal;
import java.util.List;

public record VehicleResponse(
    String vehicleId,
    String vehicleName,
    String brand,
    String model,
    String category,
    String fuelType,
    String registrationNumber,
    String description,
    List<VehicleSpecificationResponse> specifications,
    BigDecimal pricePerHour,
    BigDecimal dailyRentalCap,
    BigDecimal depositAmount,
    String locationBranch,
    String availabilityStatus,
    List<VehicleImageResponse> images
) {
}
