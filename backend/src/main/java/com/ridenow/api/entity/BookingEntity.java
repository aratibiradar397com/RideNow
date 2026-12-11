package com.ridenow.api.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "bookings")
public class BookingEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "booking_number", nullable = false, unique = true, length = 40)
    private String bookingNumber;

    @Column(name = "idempotency_key", nullable = false, unique = true, length = 128)
    private String idempotencyKey;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private UserEntity customer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vehicle_id", nullable = false)
    private VehicleEntity vehicle;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pickup_branch_id", nullable = false)
    private BranchEntity pickupBranch;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "return_branch_id", nullable = false)
    private BranchEntity returnBranch;

    @Column(name = "pickup_at", nullable = false)
    private LocalDateTime pickupAt;

    @Column(name = "return_at", nullable = false)
    private LocalDateTime returnAt;

    @Column(name = "rental_duration_hours", nullable = false, precision = 10, scale = 4)
    private BigDecimal rentalDurationHours;

    @Column(name = "started_hours", nullable = false)
    private int startedHours;

    @Column(name = "rental_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal rentalAmount;

    @Column(name = "deposit_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal depositAmount;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false, length = 16)
    private PaymentStatus paymentStatus = PaymentStatus.PENDING;

    @Enumerated(EnumType.STRING)
    @Column(name = "booking_status", nullable = false, length = 24)
    private BookingStatus bookingStatus = BookingStatus.PENDING;

    @Column(name = "hold_expires_at")
    private LocalDateTime holdExpiresAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(nullable = false)
    private long version;

    protected BookingEntity() {
    }

    public BookingEntity(
        String bookingNumber,
        String idempotencyKey,
        UserEntity customer,
        VehicleEntity vehicle,
        BranchEntity pickupBranch,
        LocalDateTime pickupAt,
        LocalDateTime returnAt,
        BigDecimal rentalDurationHours,
        int startedHours,
        BigDecimal rentalAmount,
        BigDecimal depositAmount,
        LocalDateTime holdExpiresAt
    ) {
        this.bookingNumber = bookingNumber;
        this.idempotencyKey = idempotencyKey;
        this.customer = customer;
        this.vehicle = vehicle;
        this.pickupBranch = pickupBranch;
        this.returnBranch = pickupBranch;
        this.pickupAt = pickupAt;
        this.returnAt = returnAt;
        this.rentalDurationHours = rentalDurationHours;
        this.startedHours = startedHours;
        this.rentalAmount = rentalAmount;
        this.depositAmount = depositAmount;
        this.holdExpiresAt = holdExpiresAt;
    }

    public void cancel() {
        this.bookingStatus = BookingStatus.CANCELLED;
        this.holdExpiresAt = null;
    }

    public void updateStatus(BookingStatus bookingStatus) {
        this.bookingStatus = bookingStatus;
        if (bookingStatus != BookingStatus.PENDING && bookingStatus != BookingStatus.PENDING_PAYMENT) {
            this.holdExpiresAt = null;
        }
    }

    public void updatePaymentStatus(PaymentStatus paymentStatus) {
        this.paymentStatus = paymentStatus;
        if (paymentStatus == PaymentStatus.FAILED) {
            this.holdExpiresAt = null;
        }
    }

    public Long getId() {
        return id;
    }

    public String getBookingNumber() {
        return bookingNumber;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public UserEntity getCustomer() {
        return customer;
    }

    public VehicleEntity getVehicle() {
        return vehicle;
    }

    public BranchEntity getPickupBranch() {
        return pickupBranch;
    }

    public BranchEntity getReturnBranch() {
        return returnBranch;
    }

    public LocalDateTime getPickupAt() {
        return pickupAt;
    }

    public LocalDateTime getReturnAt() {
        return returnAt;
    }

    public BigDecimal getRentalDurationHours() {
        return rentalDurationHours;
    }

    public int getStartedHours() {
        return startedHours;
    }

    public BigDecimal getRentalAmount() {
        return rentalAmount;
    }

    public BigDecimal getDepositAmount() {
        return depositAmount;
    }

    public PaymentStatus getPaymentStatus() {
        return paymentStatus;
    }

    public BookingStatus getBookingStatus() {
        return bookingStatus;
    }

    public LocalDateTime getHoldExpiresAt() {
        return holdExpiresAt;
    }

    public void markPaymentPendingDeposit() {
        this.bookingStatus = BookingStatus.PENDING_PAYMENT;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
