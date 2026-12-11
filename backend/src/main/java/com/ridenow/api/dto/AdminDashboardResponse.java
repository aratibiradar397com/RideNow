package com.ridenow.api.dto;

public record AdminDashboardResponse(
    long totalBookings,
    long totalCustomers,
    long totalVehicles,
    long availableVehicles,
    long rentedVehicles,
    long pendingBookings,
    long confirmedBookings,
    long completedBookings,
    long cancelledBookings
) {
}
