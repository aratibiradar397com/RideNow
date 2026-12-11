package com.ridenow.api.dto;

import java.math.BigDecimal;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record VehicleUpsertRequest(
    @NotBlank @Size(max = 160) String vehicleName,
    @NotBlank @Size(max = 100) String brand,
    @NotBlank @Size(max = 120) String model,
    @NotBlank @Pattern(regexp = "BIKE|SCOOTER") String category,
    @NotBlank @Pattern(regexp = "PETROL|ELECTRIC") String fuelType,
    @NotBlank @Size(max = 32) String registrationNumber,
    @NotBlank @Size(max = 10000) String description,
    @NotNull @DecimalMin(value = "0.01") BigDecimal pricePerHour,
    @NotNull @DecimalMin(value = "0.01") BigDecimal dailyRentalCap,
    @NotNull @DecimalMin(value = "0.00") BigDecimal depositAmount,
    @NotBlank @Size(max = 120) String locationBranch,
    @NotBlank @Pattern(regexp = "AVAILABLE|RENTED|MAINTENANCE") String availabilityStatus,
    @NotNull @Valid List<VehicleSpecificationRequest> specifications,
    @NotNull @Valid List<VehicleImageRequest> images
) {
}
