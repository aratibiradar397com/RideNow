package com.ridenow.api.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ridenow.api.entity.BranchEntity;

public interface BranchRepository extends JpaRepository<BranchEntity, Long> {

    List<BranchEntity> findAllByActiveTrueOrderByCityAscNameAsc();

    Optional<BranchEntity> findFirstByBranchCodeIgnoreCaseAndActiveTrueOrCityIgnoreCaseAndActiveTrueOrNameIgnoreCaseAndActiveTrue(
        String branchCode,
        String city,
        String name
    );
}