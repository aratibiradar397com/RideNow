package com.ridenow.api.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "vehicle_specifications")
public class VehicleSpecificationEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vehicle_id", nullable = false)
    private VehicleEntity vehicle;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(name = "spec_value", nullable = false, length = 255)
    private String value;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    protected VehicleSpecificationEntity() {
    }

    public VehicleSpecificationEntity(VehicleEntity vehicle, String name, String value, int sortOrder) {
        this.vehicle = vehicle;
        this.name = name;
        this.value = value;
        this.sortOrder = sortOrder;
    }

    public String getName() {
        return name;
    }

    public String getValue() {
        return value;
    }

    public int getSortOrder() {
        return sortOrder;
    }
}
