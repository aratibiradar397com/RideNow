package com.ridenow.api.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ridenow.api.dto.BranchResponse;
import com.ridenow.api.dto.VehicleResponse;
import com.ridenow.api.dto.VehicleUpsertRequest;
import com.ridenow.api.service.VehicleService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1")
public class VehicleController {
    private final VehicleService vehicleService;

    public VehicleController(VehicleService vehicleService) {
        this.vehicleService = vehicleService;
    }

    @GetMapping("/vehicles")
    public List<VehicleResponse> searchVehicles(
        @RequestParam(required = false) String location,
        @RequestParam(required = false) String category,
        @RequestParam(required = false) String fuelType,
        @RequestParam(required = false) String availabilityStatus,
        @RequestParam(required = false, name = "search") String searchTerm
    ) {
        return vehicleService.search(location, category, fuelType, availabilityStatus, searchTerm);
    }

    @GetMapping("/vehicles/{vehicleId}")
    public VehicleResponse getVehicle(@PathVariable Long vehicleId) {
        return vehicleService.getVehicle(vehicleId);
    }

    @GetMapping("/branches")
    public List<BranchResponse> getBranches() {
        return vehicleService.listBranches();
    }

    @PostMapping("/vehicles")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public VehicleResponse createVehicle(@Valid @RequestBody VehicleUpsertRequest request) {
        return vehicleService.create(request);
    }

    @PutMapping("/vehicles/{vehicleId}")
    @PreAuthorize("hasRole('ADMIN')")
    public VehicleResponse updateVehicle(
        @PathVariable Long vehicleId,
        @Valid @RequestBody VehicleUpsertRequest request
    ) {
        return vehicleService.update(vehicleId, request);
    }

    @PatchMapping("/vehicles/{vehicleId}/availability")
    @PreAuthorize("hasRole('ADMIN')")
    public VehicleResponse updateAvailability(
        @PathVariable Long vehicleId,
        @Valid @RequestBody AvailabilityStatusRequest request
    ) {
        return vehicleService.updateAvailability(vehicleId, request.availabilityStatus());
    }

    @DeleteMapping("/vehicles/{vehicleId}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivateVehicle(@PathVariable Long vehicleId) {
        vehicleService.deactivate(vehicleId);
    }

    public record AvailabilityStatusRequest(
        @jakarta.validation.constraints.NotBlank
        @jakarta.validation.constraints.Pattern(regexp = "AVAILABLE|RENTED|MAINTENANCE")
        String availabilityStatus
    ) {
    }
}
