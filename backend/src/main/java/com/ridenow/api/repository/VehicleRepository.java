package com.ridenow.api.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.ridenow.api.entity.VehicleEntity;

import jakarta.persistence.LockModeType;

public interface VehicleRepository extends JpaRepository<VehicleEntity, Long> {
    long countByActiveTrue();

    long countByActiveTrueAndAvailabilityStatus(com.ridenow.api.entity.VehicleAvailability availabilityStatus);

    @EntityGraph(attributePaths = {"category", "branch", "images", "specifications"})
    @Query("""
        select distinct vehicle from VehicleEntity vehicle
        join vehicle.category category
        join vehicle.branch branch
        left join vehicle.images
        left join vehicle.specifications
        where vehicle.active = true
          and (:location is null or lower(branch.city) = lower(:location) or lower(branch.name) = lower(:location))
          and (:categoryCode is null or category.code = :categoryCode)
          and (:fuelType is null or vehicle.fuelType = :fuelType)
          and (:availabilityStatus is null or vehicle.availabilityStatus = :availabilityStatus)
          and (:searchTerm is null or lower(vehicle.vehicleName) like lower(concat('%', :searchTerm, '%'))
               or lower(vehicle.brand) like lower(concat('%', :searchTerm, '%'))
               or lower(vehicle.model) like lower(concat('%', :searchTerm, '%')))
        order by vehicle.vehicleName
        """)
    List<VehicleEntity> search(
        @Param("location") String location,
        @Param("categoryCode") String categoryCode,
        @Param("fuelType") com.ridenow.api.entity.FuelType fuelType,
        @Param("availabilityStatus") com.ridenow.api.entity.VehicleAvailability availabilityStatus,
        @Param("searchTerm") String searchTerm
    );

    @EntityGraph(attributePaths = {"category", "branch", "images", "specifications"})
    Optional<VehicleEntity> findByIdAndActiveTrue(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select vehicle from VehicleEntity vehicle where vehicle.id = :id and vehicle.active = true")
    Optional<VehicleEntity> findActiveByIdForUpdate(@Param("id") Long id);

    boolean existsByRegistrationNumberIgnoreCaseAndIdNot(String registrationNumber, Long id);

    boolean existsByRegistrationNumberIgnoreCase(String registrationNumber);
}
