package com.ridenow.api.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ridenow.api.entity.VehicleCategoryEntity;

public interface VehicleCategoryRepository extends JpaRepository<VehicleCategoryEntity, Long> {
    Optional<VehicleCategoryEntity> findByCode(String code);
}
