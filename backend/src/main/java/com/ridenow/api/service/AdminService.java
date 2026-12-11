package com.ridenow.api.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ridenow.api.dto.AdminDashboardResponse;
import com.ridenow.api.dto.CustomerResponse;
import com.ridenow.api.entity.BookingStatus;
import com.ridenow.api.entity.UserEntity;
import com.ridenow.api.entity.VehicleAvailability;
import com.ridenow.api.repository.BookingRepository;
import com.ridenow.api.repository.UserRepository;
import com.ridenow.api.repository.VehicleRepository;

@Service
public class AdminService {
    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;
    private final VehicleRepository vehicleRepository;

    public AdminService(
        BookingRepository bookingRepository,
        UserRepository userRepository,
        VehicleRepository vehicleRepository
    ) {
        this.bookingRepository = bookingRepository;
        this.userRepository = userRepository;
        this.vehicleRepository = vehicleRepository;
    }

    @Transactional(readOnly = true)
    public AdminDashboardResponse dashboard() {
        return new AdminDashboardResponse(
            bookingRepository.count(),
            userRepository.countCustomers(),
            vehicleRepository.countByActiveTrue(),
            vehicleRepository.countByActiveTrueAndAvailabilityStatus(VehicleAvailability.AVAILABLE),
            vehicleRepository.countByActiveTrueAndAvailabilityStatus(VehicleAvailability.RENTED),
            bookingRepository.countByBookingStatusIn(List.of(BookingStatus.PENDING, BookingStatus.PENDING_PAYMENT)),
            bookingRepository.countByBookingStatus(BookingStatus.CONFIRMED),
            bookingRepository.countByBookingStatus(BookingStatus.COMPLETED),
            bookingRepository.countByBookingStatus(BookingStatus.CANCELLED)
        );
    }

    @Transactional(readOnly = true)
    public List<CustomerResponse> customers(String search) {
        String query = search == null || search.isBlank() ? null : search.trim();
        return userRepository.searchCustomers(query).stream()
            .map(this::toCustomerResponse)
            .toList();
    }

    private CustomerResponse toCustomerResponse(UserEntity customer) {
        return new CustomerResponse(
            customer.getId().toString(),
            customer.getFullName(),
            customer.getEmail(),
            customer.getPhoneNumber(),
            customer.getAccountStatus().name(),
            customer.getCreatedAt(),
            customer.getRoles().stream().map(role -> role.getCode()).collect(java.util.stream.Collectors.toSet())
        );
    }
}
