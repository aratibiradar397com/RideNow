package com.ridenow.api.service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ridenow.api.dto.BranchResponse;
import com.ridenow.api.dto.VehicleImageResponse;
import com.ridenow.api.dto.VehicleResponse;
import com.ridenow.api.dto.VehicleSpecificationResponse;
import com.ridenow.api.dto.VehicleUpsertRequest;
import com.ridenow.api.entity.BranchEntity;
import com.ridenow.api.entity.FuelType;
import com.ridenow.api.entity.VehicleAvailability;
import com.ridenow.api.entity.VehicleCategoryEntity;
import com.ridenow.api.entity.VehicleEntity;
import com.ridenow.api.entity.VehicleImageEntity;
import com.ridenow.api.entity.VehicleSpecificationEntity;
import com.ridenow.api.exception.ApiException;
import com.ridenow.api.repository.BranchRepository;
import com.ridenow.api.repository.VehicleCategoryRepository;
import com.ridenow.api.repository.VehicleRepository;

@Service
public class VehicleService {
    private final VehicleRepository vehicleRepository;
    private final VehicleCategoryRepository categoryRepository;
    private final BranchRepository branchRepository;

    public VehicleService(
            VehicleRepository vehicleRepository,
            VehicleCategoryRepository categoryRepository,
            BranchRepository branchRepository) {
        this.vehicleRepository = vehicleRepository;
        this.categoryRepository = categoryRepository;
        this.branchRepository = branchRepository;
    }

    @Transactional(readOnly = true)
    public List<VehicleResponse> search(
            String location,
            String category,
            String fuelType,
            String availabilityStatus,
            String searchTerm) {
        return vehicleRepository.search(
                blankToNull(location),
                parseCode(category, "category"),
                parseEnum(fuelType, FuelType.class, "fuelType"),
                parseEnum(availabilityStatus, VehicleAvailability.class, "availabilityStatus"),
                blankToNull(searchTerm)).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public VehicleResponse getVehicle(Long vehicleId) {
        return vehicleRepository.findByIdAndActiveTrue(vehicleId)
                .map(this::toResponse)
                .orElseThrow(() -> ApiException.notFound("Vehicle"));
    }

    @Transactional(readOnly = true)
    public List<BranchResponse> listBranches() {
        return branchRepository.findAllByActiveTrueOrderByCityAscNameAsc().stream()
                .map(branch -> new BranchResponse(
                        String.valueOf(branch.getId()),
                        branch.getBranchCode(),
                        branch.getName(),
                        branch.getCity(),
                        branch.getAddress()))
                .toList();
    }

    @Transactional
    public VehicleResponse create(VehicleUpsertRequest request) {
        if (vehicleRepository.existsByRegistrationNumberIgnoreCase(request.registrationNumber().trim())) {
            throw ApiException.conflict("A vehicle with this registration number already exists.");
        }
        VehicleCategoryEntity category = findCategory(request.category());
        BranchEntity branch = findBranch(request.locationBranch());
        VehicleEntity vehicle = new VehicleEntity(
                "RN-VEH-" + UUID.randomUUID(),
                request.vehicleName().trim(),
                request.brand().trim(),
                request.model().trim(),
                category,
                FuelType.valueOf(request.fuelType()),
                request.registrationNumber().trim(),
                request.description().trim(),
                request.pricePerHour(),
                request.dailyRentalCap(),
                request.depositAmount(),
                branch,
                VehicleAvailability.valueOf(request.availabilityStatus()));
        vehicle.replaceImages(imagesFor(vehicle, request));
        vehicle.replaceSpecifications(specificationsFor(vehicle, request));
        return toResponse(vehicleRepository.save(vehicle));
    }

    @Transactional
    public VehicleResponse update(Long vehicleId, VehicleUpsertRequest request) {
        VehicleEntity vehicle = vehicleRepository.findByIdAndActiveTrue(vehicleId)
                .orElseThrow(() -> ApiException.notFound("Vehicle"));
        if (vehicleRepository.existsByRegistrationNumberIgnoreCaseAndIdNot(
                request.registrationNumber().trim(), vehicleId)) {
            throw ApiException.conflict("A vehicle with this registration number already exists.");
        }
        vehicle.update(
                request.vehicleName().trim(),
                request.brand().trim(),
                request.model().trim(),
                findCategory(request.category()),
                FuelType.valueOf(request.fuelType()),
                request.registrationNumber().trim(),
                request.description().trim(),
                request.pricePerHour(),
                request.dailyRentalCap(),
                request.depositAmount(),
                findBranch(request.locationBranch()),
                VehicleAvailability.valueOf(request.availabilityStatus()));
        vehicle.replaceImages(imagesFor(vehicle, request));
        vehicle.replaceSpecifications(specificationsFor(vehicle, request));
        return toResponse(vehicle);
    }

    @Transactional
    public VehicleResponse updateAvailability(Long vehicleId, String status) {
        VehicleEntity vehicle = vehicleRepository.findByIdAndActiveTrue(vehicleId)
                .orElseThrow(() -> ApiException.notFound("Vehicle"));
        vehicle.updateAvailability(parseEnum(status, VehicleAvailability.class, "availabilityStatus"));
        return toResponse(vehicle);
    }

    @Transactional
    public void deactivate(Long vehicleId) {
        VehicleEntity vehicle = vehicleRepository.findByIdAndActiveTrue(vehicleId)
                .orElseThrow(() -> ApiException.notFound("Vehicle"));
        vehicle.deactivate();
    }

    @Transactional(readOnly = true)
    public BranchEntity findBranch(String location) {
        String value = location.trim();

        return branchRepository
                .findFirstByBranchCodeIgnoreCaseAndActiveTrueOrCityIgnoreCaseAndActiveTrueOrNameIgnoreCaseAndActiveTrue(
                        value, value, value)
                .orElseThrow(() -> ApiException.badRequest("Choose an active RideNow pickup branch."));
    }

    private VehicleCategoryEntity findCategory(String code) {
        return categoryRepository.findByCode(code)
                .orElseThrow(() -> ApiException.badRequest("Vehicle category must be BIKE or SCOOTER."));
    }

    private Set<VehicleImageEntity> imagesFor(VehicleEntity vehicle, VehicleUpsertRequest request) {
        Set<VehicleImageEntity> images = new LinkedHashSet<>();
        for (int index = 0; index < request.images().size(); index++) {
            var image = request.images().get(index);
            images.add(new VehicleImageEntity(vehicle, image.url().trim(), image.altText().trim(), index));
        }
        return images;
    }

    private Set<VehicleSpecificationEntity> specificationsFor(VehicleEntity vehicle, VehicleUpsertRequest request) {
        Set<VehicleSpecificationEntity> specifications = new LinkedHashSet<>();
        for (int index = 0; index < request.specifications().size(); index++) {
            var specification = request.specifications().get(index);
            specifications.add(new VehicleSpecificationEntity(
                    vehicle, specification.name().trim(), specification.value().trim(), index));
        }
        return specifications;
    }

    private VehicleResponse toResponse(VehicleEntity vehicle) {
        return new VehicleResponse(
                String.valueOf(vehicle.getId()),
                vehicle.getVehicleName(),
                vehicle.getBrand(),
                vehicle.getModel(),
                vehicle.getCategory().getCode(),
                vehicle.getFuelType().name(),
                vehicle.getRegistrationNumber(),
                vehicle.getDescription(),
                vehicle.getSpecifications().stream()
                        .map(item -> new VehicleSpecificationResponse(item.getName(), item.getValue()))
                        .toList(),
                vehicle.getPricePerHour(),
                vehicle.getDailyRentalCap(),
                vehicle.getDepositAmount(),
                vehicle.getBranch().getCity(),
                vehicle.getAvailabilityStatus().name(),
                vehicle.getImages().stream()
                        .map(item -> new VehicleImageResponse(item.getUrl(), item.getAltText()))
                        .toList());
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String parseCode(String value, String field) {
        String code = blankToNull(value);
        if (code != null && !Set.of("BIKE", "SCOOTER").contains(code.toUpperCase(Locale.ROOT))) {
            throw ApiException.badRequest("Unsupported " + field + " filter.");
        }
        return code == null ? null : code.toUpperCase(Locale.ROOT);
    }

    private <T extends Enum<T>> T parseEnum(String value, Class<T> enumType, String field) {
        String normalized = blankToNull(value);
        if (normalized == null)
            return null;
        try {
            return Enum.valueOf(enumType, normalized.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw ApiException.badRequest("Unsupported " + field + " filter.");
        }
    }
}
