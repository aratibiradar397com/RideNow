package com.ridenow.api.controller;

import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ridenow.api.dto.AvailabilityResponse;
import com.ridenow.api.dto.BookingCreateRequest;
import com.ridenow.api.dto.BookingQuoteResponse;
import com.ridenow.api.dto.BookingResponse;
import com.ridenow.api.dto.BookingStatusUpdateRequest;
import com.ridenow.api.security.RideNowPrincipal;
import com.ridenow.api.service.BookingService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1")
public class BookingController {
    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @GetMapping("/vehicles/availability")
    public AvailabilityResponse checkAvailability(
        @RequestParam String vehicleId,
        @RequestParam String pickupLocation,
        @RequestParam OffsetDateTime pickupDateTime,
        @RequestParam OffsetDateTime returnDateTime
    ) {
        return bookingService.availability(vehicleId, pickupLocation, pickupDateTime, returnDateTime);
    }

    @GetMapping("/bookings/quote")
    public BookingQuoteResponse quote(
        @RequestParam String vehicleId,
        @RequestParam String pickupLocation,
        @RequestParam OffsetDateTime pickupDateTime,
        @RequestParam OffsetDateTime returnDateTime
    ) {
        return bookingService.quote(vehicleId, pickupLocation, pickupDateTime, returnDateTime);
    }

    @PostMapping("/bookings")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CUSTOMER')")
    public BookingResponse create(
        @AuthenticationPrincipal RideNowPrincipal principal,
        @RequestHeader("Idempotency-Key") String idempotencyKey,
        @Valid @RequestBody BookingCreateRequest request
    ) {
        return bookingService.create(principal.userId(), idempotencyKey, request);
    }

    @GetMapping("/bookings")
    @PreAuthorize("hasRole('ADMIN')")
    public List<BookingResponse> listAll(@RequestParam(required = false) String bookingStatus) {
        return bookingService.listAll(bookingStatus);
    }

    @GetMapping("/customers/me/bookings")
    @PreAuthorize("hasRole('CUSTOMER')")
    public List<BookingResponse> listCustomerBookings(@AuthenticationPrincipal RideNowPrincipal principal) {
        return bookingService.listCustomerBookings(principal.userId());
    }

    @GetMapping("/bookings/{bookingId}")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public BookingResponse getBooking(
        @PathVariable Long bookingId,
        @AuthenticationPrincipal RideNowPrincipal principal
    ) {
        return bookingService.getForCustomer(
            bookingId, principal.userId(), principal.roles().contains("ADMIN")
        );
    }

    @PostMapping("/bookings/{bookingId}/cancellation")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public BookingResponse cancel(
        @PathVariable Long bookingId,
        @AuthenticationPrincipal RideNowPrincipal principal
    ) {
        return bookingService.cancel(
            bookingId, principal.userId(), principal.roles().contains("ADMIN")
        );
    }

    @PatchMapping("/bookings/{bookingId}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public BookingResponse updateStatus(
        @PathVariable Long bookingId,
        @AuthenticationPrincipal RideNowPrincipal principal,
        @Valid @RequestBody BookingStatusUpdateRequest request
    ) {
        return bookingService.updateStatus(bookingId, request.bookingStatus(), principal.userId());
    }
}
