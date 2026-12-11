package com.ridenow.api.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ridenow.api.entity.BookingStatusHistoryEntity;

public interface BookingStatusHistoryRepository extends JpaRepository<BookingStatusHistoryEntity, Long> {
}
