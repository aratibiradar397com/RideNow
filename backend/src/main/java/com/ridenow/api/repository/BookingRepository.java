package com.ridenow.api.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Collection;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.ridenow.api.entity.BookingEntity;
import com.ridenow.api.entity.BookingStatus;

import jakarta.persistence.LockModeType;

public interface BookingRepository extends JpaRepository<BookingEntity, Long> {
    @org.springframework.data.jpa.repository.Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select booking from BookingEntity booking where booking.id = :id")
    Optional<BookingEntity> findByIdForUpdate(@Param("id") Long id);

    @EntityGraph(attributePaths = {"customer", "vehicle", "pickupBranch", "returnBranch"})
    Optional<BookingEntity> findByIdempotencyKey(String idempotencyKey);

    @EntityGraph(attributePaths = {"customer", "vehicle", "pickupBranch", "returnBranch"})
    Optional<BookingEntity> findById(Long id);

    @EntityGraph(attributePaths = {"customer", "vehicle", "pickupBranch", "returnBranch"})
    Optional<BookingEntity> findByIdAndCustomer_Id(Long id, Long customerId);

    @EntityGraph(attributePaths = {"customer", "vehicle", "pickupBranch", "returnBranch"})
    List<BookingEntity> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = {"customer", "vehicle", "pickupBranch", "returnBranch"})
    List<BookingEntity> findAllByBookingStatusOrderByCreatedAtDesc(BookingStatus bookingStatus);

    @EntityGraph(attributePaths = {"customer", "vehicle", "pickupBranch", "returnBranch"})
    List<BookingEntity> findAllByCustomerIdOrderByCreatedAtDesc(Long customerId);

    @Query("""
        select count(booking) from BookingEntity booking
        where booking.vehicle.id = :vehicleId
          and booking.bookingStatus in :blockingStatuses
          and (booking.bookingStatus not in :holdStatuses
               or booking.holdExpiresAt is null
               or booking.holdExpiresAt > :now)
          and booking.pickupAt < :requestedReturn
          and booking.returnAt > :requestedPickup
        """)
    long countOverlappingBookings(
        @Param("vehicleId") Long vehicleId,
        @Param("blockingStatuses") List<BookingStatus> blockingStatuses,
        @Param("holdStatuses") List<BookingStatus> holdStatuses,
        @Param("now") LocalDateTime now,
        @Param("requestedPickup") LocalDateTime requestedPickup,
        @Param("requestedReturn") LocalDateTime requestedReturn
    );

    @Query("""
        select count(booking) from BookingEntity booking
        where booking.vehicle.id = :vehicleId
          and booking.bookingStatus in :statuses
          and booking.returnAt > :now
        """)
    long countFutureBookings(
        @Param("vehicleId") Long vehicleId,
        @Param("statuses") List<BookingStatus> statuses,
        @Param("now") LocalDateTime now
    );

    boolean existsByCustomerIdAndIdempotencyKey(Long customerId, String idempotencyKey);

    long countByBookingStatus(BookingStatus bookingStatus);

    long countByBookingStatusIn(Collection<BookingStatus> bookingStatuses);
}
