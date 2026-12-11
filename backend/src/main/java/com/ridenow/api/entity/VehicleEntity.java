package com.ridenow.api.entity;

import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.Set;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "vehicles")
public class VehicleEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "vehicle_code", nullable = false, unique = true, length = 64)
    private String vehicleCode;

    @Column(name = "vehicle_name", nullable = false, length = 160)
    private String vehicleName;

    @Column(nullable = false, length = 100)
    private String brand;

    @Column(nullable = false, length = 120)
    private String model;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private VehicleCategoryEntity category;

    @Enumerated(EnumType.STRING)
    @Column(name = "fuel_type", nullable = false, length = 16)
    private FuelType fuelType;

    @Column(name = "registration_number", nullable = false, unique = true, length = 32)
    private String registrationNumber;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "price_per_hour", nullable = false, precision = 10, scale = 2)
    private BigDecimal pricePerHour;

    @Column(name = "daily_rental_cap", nullable = false, precision = 10, scale = 2)
    private BigDecimal dailyRentalCap;

    @Column(name = "deposit_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal depositAmount;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "branch_id", nullable = false)
    private BranchEntity branch;

    @Enumerated(EnumType.STRING)
    @Column(name = "availability_status", nullable = false, length = 16)
    private VehicleAvailability availabilityStatus = VehicleAvailability.AVAILABLE;

    @Column(nullable = false)
    private boolean active = true;

    @Version
    @Column(nullable = false)
    private long version;

    @OneToMany(mappedBy = "vehicle", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder ASC")
    private Set<VehicleImageEntity> images = new LinkedHashSet<>();

    @OneToMany(mappedBy = "vehicle", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder ASC")
    private Set<VehicleSpecificationEntity> specifications = new LinkedHashSet<>();

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected VehicleEntity() {
    }

    public VehicleEntity(
        String vehicleCode,
        String vehicleName,
        String brand,
        String model,
        VehicleCategoryEntity category,
        FuelType fuelType,
        String registrationNumber,
        String description,
        BigDecimal pricePerHour,
        BigDecimal dailyRentalCap,
        BigDecimal depositAmount,
        BranchEntity branch,
        VehicleAvailability availabilityStatus
    ) {
        this.vehicleCode = vehicleCode;
        this.vehicleName = vehicleName;
        this.brand = brand;
        this.model = model;
        this.category = category;
        this.fuelType = fuelType;
        this.registrationNumber = registrationNumber;
        this.description = description;
        this.pricePerHour = pricePerHour;
        this.dailyRentalCap = dailyRentalCap;
        this.depositAmount = depositAmount;
        this.branch = branch;
        this.availabilityStatus = availabilityStatus;
    }

    public void update(
        String vehicleName,
        String brand,
        String model,
        VehicleCategoryEntity category,
        FuelType fuelType,
        String registrationNumber,
        String description,
        BigDecimal pricePerHour,
        BigDecimal dailyRentalCap,
        BigDecimal depositAmount,
        BranchEntity branch,
        VehicleAvailability availabilityStatus
    ) {
        this.vehicleName = vehicleName;
        this.brand = brand;
        this.model = model;
        this.category = category;
        this.fuelType = fuelType;
        this.registrationNumber = registrationNumber;
        this.description = description;
        this.pricePerHour = pricePerHour;
        this.dailyRentalCap = dailyRentalCap;
        this.depositAmount = depositAmount;
        this.branch = branch;
        this.availabilityStatus = availabilityStatus;
    }

    public void replaceImages(Set<VehicleImageEntity> images) {
        this.images.clear();
        this.images.addAll(images);
    }

    public void replaceSpecifications(Set<VehicleSpecificationEntity> specifications) {
        this.specifications.clear();
        this.specifications.addAll(specifications);
    }

    public void updateAvailability(VehicleAvailability availabilityStatus) {
        this.availabilityStatus = availabilityStatus;
    }

    public void deactivate() {
        this.active = false;
    }

    public Long getId() {
        return id;
    }

    public String getVehicleCode() {
        return vehicleCode;
    }

    public String getVehicleName() {
        return vehicleName;
    }

    public String getBrand() {
        return brand;
    }

    public String getModel() {
        return model;
    }

    public VehicleCategoryEntity getCategory() {
        return category;
    }

    public FuelType getFuelType() {
        return fuelType;
    }

    public String getRegistrationNumber() {
        return registrationNumber;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getPricePerHour() {
        return pricePerHour;
    }

    public BigDecimal getDailyRentalCap() {
        return dailyRentalCap;
    }

    public BigDecimal getDepositAmount() {
        return depositAmount;
    }

    public BranchEntity getBranch() {
        return branch;
    }

    public VehicleAvailability getAvailabilityStatus() {
        return availabilityStatus;
    }

    public boolean isActive() {
        return active;
    }

    public Set<VehicleImageEntity> getImages() {
        return images;
    }

    public Set<VehicleSpecificationEntity> getSpecifications() {
        return specifications;
    }
}
