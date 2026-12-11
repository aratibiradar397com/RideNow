package com.ridenow.api.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ridenow.api.dto.PaymentOrderResponse;
import com.ridenow.api.dto.PaymentVerificationRequest;
import com.ridenow.api.dto.PaymentVerificationResponse;
import com.ridenow.api.security.RideNowPrincipal;
import com.ridenow.api.service.PaymentService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/bookings/{bookingId}/payments")
@PreAuthorize("hasRole('CUSTOMER')")
public class PaymentController {
    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/order")
    @ResponseStatus(HttpStatus.CREATED)
    public PaymentOrderResponse createRentalOrder(
        @PathVariable Long bookingId,
        @AuthenticationPrincipal RideNowPrincipal principal,
        @RequestHeader("Idempotency-Key") String idempotencyKey
    ) {
        return paymentService.createRentalOrder(bookingId, principal.userId(), idempotencyKey);
    }

    @PostMapping("/verify")
    public PaymentVerificationResponse verifyRentalPayment(
        @PathVariable Long bookingId,
        @AuthenticationPrincipal RideNowPrincipal principal,
        @Valid @RequestBody PaymentVerificationRequest request
    ) {
        return paymentService.verifyRentalPayment(bookingId, principal.userId(), request);
    }
}
