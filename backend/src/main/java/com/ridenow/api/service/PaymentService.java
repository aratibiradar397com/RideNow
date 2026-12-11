package com.ridenow.api.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ridenow.api.dto.PaymentOrderResponse;
import com.ridenow.api.dto.PaymentVerificationRequest;
import com.ridenow.api.dto.PaymentVerificationResponse;
import com.ridenow.api.entity.BookingEntity;
import com.ridenow.api.entity.BookingStatus;
import com.ridenow.api.entity.PaymentEntity;
import com.ridenow.api.entity.PaymentStatus;
import com.ridenow.api.exception.ApiException;
import com.ridenow.api.repository.BookingRepository;
import com.ridenow.api.repository.BookingStatusHistoryRepository;
import com.ridenow.api.repository.PaymentRepository;
import com.ridenow.api.repository.UserRepository;

@Service
public class PaymentService {
    private final BookingRepository bookingRepository;
    private final BookingStatusHistoryRepository historyRepository;
    private final PaymentRepository paymentRepository;
    private final UserRepository userRepository;
    private final RazorpayGatewayClient razorpay;

    public PaymentService(
        BookingRepository bookingRepository,
        BookingStatusHistoryRepository historyRepository,
        PaymentRepository paymentRepository,
        UserRepository userRepository,
        RazorpayGatewayClient razorpay
    ) {
        this.bookingRepository = bookingRepository;
        this.historyRepository = historyRepository;
        this.paymentRepository = paymentRepository;
        this.userRepository = userRepository;
        this.razorpay = razorpay;
    }

    @Transactional
    public PaymentOrderResponse createRentalOrder(Long bookingId, Long customerId, String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank() || idempotencyKey.length() > 128) {
            throw ApiException.badRequest("Idempotency-Key must contain 1 to 128 characters.");
        }
        PaymentEntity prior = paymentRepository.findByIdempotencyKey(idempotencyKey).orElse(null);
        if (prior != null) {
            ensureOwner(prior.getBooking(), bookingId, customerId);
            return toOrderResponse(prior);
        }

        BookingEntity booking = bookingRepository.findByIdForUpdate(bookingId)
            .orElseThrow(() -> ApiException.notFound("Booking"));
        ensureOwner(booking, bookingId, customerId);
        if (booking.getBookingStatus() != BookingStatus.PENDING
            && booking.getBookingStatus() != BookingStatus.PENDING_PAYMENT) {
            throw ApiException.conflict("A payment order cannot be created for this booking status.");
        }
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        if (booking.getHoldExpiresAt() == null || !booking.getHoldExpiresAt().isAfter(now)) {
            throw ApiException.conflict("The booking hold has expired. Check availability and create a new booking.");
        }
        if (booking.getPaymentStatus() == PaymentStatus.PAID) {
            throw ApiException.conflict("The rental payment has already been completed.");
        }
        BigDecimal amount = booking.getRentalAmount();
        long amountMinor = amount.movePointRight(2).longValueExact();
        String orderId = razorpay.createOrder(amountMinor, booking.getBookingNumber(), bookingId.toString());
        PaymentEntity payment = paymentRepository.save(new PaymentEntity(
            booking, "RAZORPAY", orderId, idempotencyKey, amount, "INR"
        ));
        return toOrderResponse(payment);
    }

    @Transactional
    public PaymentVerificationResponse verifyRentalPayment(
        Long bookingId,
        Long customerId,
        PaymentVerificationRequest request
    ) {
        PaymentEntity payment = paymentRepository.findByProviderOrderId(request.providerOrderId())
            .orElseThrow(() -> ApiException.notFound("Payment order"));
        BookingEntity booking = payment.getBooking();
        ensureOwner(booking, bookingId, customerId);
        if (payment.getPaymentStatus() == PaymentStatus.PAID) {
            return new PaymentVerificationResponse(
                booking.getId().toString(), "PAID", booking.getBookingStatus().name(), "DEPOSIT_AUTHORIZATION_REQUIRED"
            );
        }
        if (!razorpay.hasValidSignature(
            request.providerOrderId(), request.providerPaymentId(), request.signature()
        )) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PAYMENT_SIGNATURE", "Payment verification failed.");
        }
        long expectedAmount = payment.getAmount().movePointRight(2).longValueExact();
        RazorpayGatewayClient.VerifiedPayment verified = razorpay.verifyCapturedPayment(
            request.providerOrderId(), request.providerPaymentId(), expectedAmount
        );
        String oldStatus = booking.getBookingStatus().name();
        payment.markPaid(verified.paymentId());
        booking.updatePaymentStatus(PaymentStatus.PAID);
        booking.markPaymentPendingDeposit();
        historyRepository.save(new com.ridenow.api.entity.BookingStatusHistoryEntity(
            booking,
            userRepository.findById(customerId).orElseThrow(() -> ApiException.notFound("Customer")),
            oldStatus,
            BookingStatus.PENDING_PAYMENT.name(),
            "Rental payment verified; separate deposit authorization is still required."
        ));
        return new PaymentVerificationResponse(
            booking.getId().toString(), "PAID", booking.getBookingStatus().name(), "DEPOSIT_AUTHORIZATION_REQUIRED"
        );
    }

    private void ensureOwner(BookingEntity booking, Long bookingId, Long customerId) {
        if (!booking.getId().equals(bookingId) || !booking.getCustomer().getId().equals(customerId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "You cannot access this booking's payment.");
        }
    }

    private PaymentOrderResponse toOrderResponse(PaymentEntity payment) {
        return new PaymentOrderResponse(
            payment.getBooking().getId().toString(),
            payment.getProviderOrderId(),
            razorpay.keyId(),
            payment.getAmount().movePointRight(2).longValueExact(),
            payment.getCurrency(),
            payment.getPaymentStatus().name()
        );
    }
}
