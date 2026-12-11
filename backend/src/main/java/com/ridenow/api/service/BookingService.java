package com.ridenow.api.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ridenow.api.dto.AvailabilityResponse;
import com.ridenow.api.dto.BookingCreateRequest;
import com.ridenow.api.dto.BookingQuoteResponse;
import com.ridenow.api.dto.BookingResponse;
import com.ridenow.api.dto.RentalDurationResponse;
import com.ridenow.api.entity.BookingEntity;
import com.ridenow.api.entity.BookingStatus;
import com.ridenow.api.entity.BookingStatusHistoryEntity;
import com.ridenow.api.entity.PaymentStatus;
import com.ridenow.api.entity.UserEntity;
import com.ridenow.api.entity.VehicleAvailability;
import com.ridenow.api.entity.VehicleEntity;
import com.ridenow.api.exception.ApiException;
import com.ridenow.api.repository.BookingRepository;
import com.ridenow.api.repository.BookingStatusHistoryRepository;
import com.ridenow.api.repository.UserRepository;
import com.ridenow.api.repository.VehicleRepository;

@Service
public class BookingService {
    private static final List<BookingStatus> BLOCKING_STATUSES = List.of(
        BookingStatus.PENDING,
        BookingStatus.CONFIRMED,
        BookingStatus.PENDING_PAYMENT
    );
    private static final Duration RETURN_GRACE_PERIOD = Duration.ofMinutes(15);
    private static final Duration FREE_CANCELLATION_WINDOW = Duration.ofHours(12);

    private final BookingRepository bookingRepository;
    private final BookingStatusHistoryRepository historyRepository;
    private final VehicleRepository vehicleRepository;
    private final UserRepository userRepository;
    private final VehicleService vehicleService;
    private final long holdDurationMinutes;

    public BookingService(
        BookingRepository bookingRepository,
        BookingStatusHistoryRepository historyRepository,
        VehicleRepository vehicleRepository,
        UserRepository userRepository,
        VehicleService vehicleService,
        @Value("${ridenow.booking.hold-duration-minutes}") long holdDurationMinutes
    ) {
        if (holdDurationMinutes < 1 || holdDurationMinutes > 60) {
            throw new IllegalStateException("Booking payment hold must be between 1 and 60 minutes.");
        }
        this.bookingRepository = bookingRepository;
        this.historyRepository = historyRepository;
        this.vehicleRepository = vehicleRepository;
        this.userRepository = userRepository;
        this.vehicleService = vehicleService;
        this.holdDurationMinutes = holdDurationMinutes;
    }

    @Transactional(readOnly = true)
    public AvailabilityResponse availability(
        String vehicleId,
        String pickupLocation,
        OffsetDateTime pickupDateTime,
        OffsetDateTime returnDateTime
    ) {
        long id = parseId(vehicleId, "vehicleId");
        VehicleEntity vehicle = vehicleRepository.findByIdAndActiveTrue(id)
            .orElseThrow(() -> ApiException.notFound("Vehicle"));
        var branch = vehicleService.findBranch(pickupLocation);
        LocalDateTime pickupAt = toUtcLocal(pickupDateTime);
        LocalDateTime returnAt = toUtcLocal(returnDateTime);
        validateRentalPeriod(pickupAt, returnAt);

        boolean correctBranch = branch.getId().equals(vehicle.getBranch().getId());
        boolean available = correctBranch && vehicle.getAvailabilityStatus() == VehicleAvailability.AVAILABLE
            && !hasConflict(vehicle.getId(), pickupAt, returnAt);
        return new AvailabilityResponse(
            String.valueOf(vehicle.getId()),
            available,
            available ? "AVAILABLE" : vehicle.getAvailabilityStatus().name(),
            branch.getCity(),
            pickupDateTime,
            returnDateTime
        );
    }

    @Transactional(readOnly = true)
    public BookingQuoteResponse quote(
        String vehicleId,
        String pickupLocation,
        OffsetDateTime pickupDateTime,
        OffsetDateTime returnDateTime
    ) {
        long id = parseId(vehicleId, "vehicleId");
        VehicleEntity vehicle = vehicleRepository.findByIdAndActiveTrue(id)
            .orElseThrow(() -> ApiException.notFound("Vehicle"));
        var branch = vehicleService.findBranch(pickupLocation);
        if (!branch.getId().equals(vehicle.getBranch().getId())) {
            throw ApiException.badRequest("Pickup must be from the branch where this vehicle is assigned.");
        }
        LocalDateTime pickupAt = toUtcLocal(pickupDateTime);
        LocalDateTime returnAt = toUtcLocal(returnDateTime);
        validateRentalPeriod(pickupAt, returnAt);
        RentalPrice price = calculatePrice(vehicle, pickupAt, returnAt);
        return new BookingQuoteResponse(
            String.valueOf(vehicle.getId()),
            branch.getCity(),
            new RentalDurationResponse(price.durationHours(), price.startedHours()),
            price.hourlyAmount(),
            price.dailyCapAmount(),
            price.rentalAmount(),
            vehicle.getDepositAmount(),
            "INR"
        );
    }

    @Transactional
    public BookingResponse create(Long customerId, String idempotencyKey, BookingCreateRequest request) {
        if (idempotencyKey == null || idempotencyKey.isBlank() || idempotencyKey.length() > 128) {
            throw ApiException.badRequest("A unique Idempotency-Key header is required.");
        }
        String normalizedKey = idempotencyKey.trim();
        BookingEntity previous = bookingRepository.findByIdempotencyKey(normalizedKey).orElse(null);
        if (previous != null) {
            if (!previous.getCustomer().getId().equals(customerId)
                || !matchesRequest(previous, request)) {
                throw ApiException.conflict("This Idempotency-Key was already used for a different booking request.");
            }
            return toResponse(previous);
        }

        long vehicleId = parseId(request.vehicleId(), "vehicleId");
        VehicleEntity vehicle = vehicleRepository.findActiveByIdForUpdate(vehicleId)
            .orElseThrow(() -> ApiException.notFound("Vehicle"));
        var pickupBranch = vehicleService.findBranch(request.pickupLocation());
        if (!pickupBranch.getId().equals(vehicle.getBranch().getId())) {
            throw ApiException.badRequest("Pickup must be from the branch where this vehicle is assigned.");
        }
        if (vehicle.getAvailabilityStatus() != VehicleAvailability.AVAILABLE) {
            throw ApiException.conflict("This vehicle is not currently available for booking.");
        }

        LocalDateTime pickupAt = toUtcLocal(request.pickupDateTime());
        LocalDateTime returnAt = toUtcLocal(request.returnDateTime());
        validateRentalPeriod(pickupAt, returnAt);
        if (hasConflict(vehicleId, pickupAt, returnAt)) {
            throw ApiException.conflict("This vehicle is already reserved for part of the selected rental period.");
        }

        UserEntity customer = userRepository.findById(customerId)
            .orElseThrow(() -> ApiException.notFound("Customer"));
        RentalPrice price = calculatePrice(vehicle, pickupAt, returnAt);
        LocalDateTime holdExpiresAt = LocalDateTime.now(ZoneOffset.UTC).plusMinutes(holdDurationMinutes);
        BookingEntity booking = new BookingEntity(
            "RN-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase(Locale.ROOT),
            normalizedKey,
            customer,
            vehicle,
            pickupBranch,
            pickupAt,
            returnAt,
            price.durationHours(),
            price.startedHours(),
            price.rentalAmount(),
            vehicle.getDepositAmount(),
            holdExpiresAt
        );
        booking = bookingRepository.saveAndFlush(booking);
        historyRepository.save(new BookingStatusHistoryEntity(
            booking, customer, null, BookingStatus.PENDING.name(), "Booking created; payment and deposit are pending."
        ));
        return toResponse(booking);
    }

    @Transactional(readOnly = true)
    public BookingResponse getForCustomer(Long bookingId, Long customerId, boolean isAdmin) {
        BookingEntity booking = bookingRepository.findById(bookingId)
            .orElseThrow(() -> ApiException.notFound("Booking"));
        if (!isAdmin && !booking.getCustomer().getId().equals(customerId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "You cannot access another customer's booking.");
        }
        return toResponse(booking);
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> listCustomerBookings(Long customerId) {
        return bookingRepository.findAllByCustomerIdOrderByCreatedAtDesc(customerId).stream()
            .map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> listAll(String bookingStatus) {
        if (bookingStatus == null || bookingStatus.isBlank()) {
            return bookingRepository.findAllByOrderByCreatedAtDesc().stream().map(this::toResponse).toList();
        }
        BookingStatus status = parseBookingStatus(bookingStatus);
        return bookingRepository.findAllByBookingStatusOrderByCreatedAtDesc(status).stream()
            .map(this::toResponse).toList();
    }

    @Transactional
    public BookingResponse cancel(Long bookingId, Long actorId, boolean isAdmin) {
        BookingEntity booking = bookingRepository.findById(bookingId)
            .orElseThrow(() -> ApiException.notFound("Booking"));
        if (!isAdmin && !booking.getCustomer().getId().equals(actorId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "You cannot cancel another customer's booking.");
        }
        if (booking.getBookingStatus() == BookingStatus.CANCELLED) {
            return toResponse(booking);
        }
        if (booking.getBookingStatus() == BookingStatus.COMPLETED) {
            throw ApiException.conflict("A completed booking cannot be cancelled.");
        }
        if (booking.getPaymentStatus() == PaymentStatus.PAID) {
            throw ApiException.conflict("A paid booking requires payment-provider refund handling before cancellation.");
        }
        if (booking.getBookingStatus() == BookingStatus.CONFIRMED
            && LocalDateTime.now(ZoneOffset.UTC).isAfter(booking.getPickupAt().minus(FREE_CANCELLATION_WINDOW))) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "CANCELLATION_POLICY_UNCONFIGURED",
                "Cancellation within 12 hours of pickup is not enabled until its applicable fee and refund policy are configured."
            );
        }

        String oldStatus = booking.getBookingStatus().name();
        booking.cancel();
        historyRepository.save(new BookingStatusHistoryEntity(
            booking,
            userRepository.findById(actorId).orElse(null),
            oldStatus,
            BookingStatus.CANCELLED.name(),
            "Cancelled before payment settlement."
        ));
        return toResponse(booking);
    }

    @Transactional
    public BookingResponse updateStatus(Long bookingId, String requestedStatus, Long adminId) {
        BookingEntity booking = bookingRepository.findById(bookingId)
            .orElseThrow(() -> ApiException.notFound("Booking"));
        BookingStatus next = parseBookingStatus(requestedStatus);
        BookingStatus current = booking.getBookingStatus();

        if (next == BookingStatus.CONFIRMED) {
            throw ApiException.conflict("A booking can only be confirmed by verified payment and deposit authorization.");
        }
        if (next == BookingStatus.CANCELLED) {
            return cancel(bookingId, adminId, true);
        }
        if (next != BookingStatus.COMPLETED || current != BookingStatus.CONFIRMED) {
            throw ApiException.conflict("This booking status transition is not allowed.");
        }
        if (booking.getPaymentStatus() != PaymentStatus.PAID) {
            throw ApiException.conflict("A booking cannot be completed before rental payment is verified.");
        }
        booking.updateStatus(next);
        historyRepository.save(new BookingStatusHistoryEntity(
            booking, userRepository.findById(adminId).orElse(null), current.name(), next.name(), "Status updated by admin."
        ));
        return toResponse(booking);
    }

    private boolean hasConflict(Long vehicleId, LocalDateTime pickupAt, LocalDateTime returnAt) {
        LocalDateTime startWithGrace = pickupAt.minus(RETURN_GRACE_PERIOD);
        return bookingRepository.countOverlappingBookings(
            vehicleId,
            BLOCKING_STATUSES,
            List.of(BookingStatus.PENDING, BookingStatus.PENDING_PAYMENT),
            LocalDateTime.now(ZoneOffset.UTC),
            startWithGrace,
            returnAt
        ) > 0;
    }

    private void validateRentalPeriod(LocalDateTime pickupAt, LocalDateTime returnAt) {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        if (!pickupAt.isAfter(now)) {
            throw ApiException.badRequest("Pickup time must be in the future.");
        }
        if (!returnAt.isAfter(pickupAt)) {
            throw ApiException.badRequest("Return time must be after pickup time.");
        }
    }

    private RentalPrice calculatePrice(VehicleEntity vehicle, LocalDateTime pickupAt, LocalDateTime returnAt) {
        Duration duration = Duration.between(pickupAt, returnAt);
        BigDecimal exactSeconds = BigDecimal.valueOf(duration.getSeconds())
            .add(BigDecimal.valueOf(duration.getNano(), 9));
        BigDecimal durationHours = exactSeconds.divide(BigDecimal.valueOf(3600), 4, RoundingMode.HALF_UP);
        long roundedHours = duration.toHours();
        if (!duration.minusHours(roundedHours).isZero()) roundedHours++;
        if (roundedHours < 1 || roundedHours > Integer.MAX_VALUE) {
            throw ApiException.badRequest("Rental duration is outside the supported range.");
        }

        int startedHours = (int) roundedHours;
        BigDecimal hourlyAmount = vehicle.getPricePerHour().multiply(BigDecimal.valueOf(startedHours));
        long capPeriods = (roundedHours + 23) / 24;
        BigDecimal dailyCapAmount = vehicle.getDailyRentalCap().multiply(BigDecimal.valueOf(capPeriods));
        BigDecimal rentalAmount = hourlyAmount.min(dailyCapAmount).setScale(2, RoundingMode.HALF_UP);
        return new RentalPrice(durationHours, startedHours, hourlyAmount, dailyCapAmount, rentalAmount);
    }

    private LocalDateTime toUtcLocal(OffsetDateTime dateTime) {
        return dateTime.withOffsetSameInstant(ZoneOffset.UTC).toLocalDateTime();
    }

    private long parseId(String value, String field) {
        try {
            long id = Long.parseLong(value);
            if (id <= 0) throw new NumberFormatException();
            return id;
        } catch (NumberFormatException exception) {
            throw ApiException.badRequest(field + " must be a positive numeric identifier.");
        }
    }

    private BookingStatus parseBookingStatus(String value) {
        try {
            return BookingStatus.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw ApiException.badRequest("Unsupported booking status.");
        }
    }

    private boolean matchesRequest(BookingEntity booking, BookingCreateRequest request) {
        try {
            return booking.getCustomer().getId() != null
                && booking.getVehicle().getId() == parseId(request.vehicleId(), "vehicleId")
                && booking.getPickupBranch().getCity().equalsIgnoreCase(request.pickupLocation().trim())
                && booking.getPickupAt().equals(toUtcLocal(request.pickupDateTime()))
                && booking.getReturnAt().equals(toUtcLocal(request.returnDateTime()));
        } catch (RuntimeException exception) {
            return false;
        }
    }

    private BookingResponse toResponse(BookingEntity booking) {
        return new BookingResponse(
            booking.getId().toString(),
            String.valueOf(booking.getCustomer().getId()),
            String.valueOf(booking.getVehicle().getId()),
            booking.getVehicle().getVehicleName(),
            booking.getPickupBranch().getCity(),
            booking.getPickupAt().atOffset(ZoneOffset.UTC),
            booking.getReturnAt().atOffset(ZoneOffset.UTC),
            new RentalDurationResponse(booking.getRentalDurationHours(), booking.getStartedHours()),
            booking.getRentalAmount(),
            booking.getDepositAmount(),
            booking.getPaymentStatus().name(),
            booking.getBookingStatus().name(),
            booking.getCreatedAt()
        );
    }

    private record RentalPrice(
        BigDecimal durationHours,
        int startedHours,
        BigDecimal hourlyAmount,
        BigDecimal dailyCapAmount,
        BigDecimal rentalAmount
    ) {
    }
}
