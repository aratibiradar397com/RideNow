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
@Table(name = "vehicle_images")
public class VehicleImageEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vehicle_id", nullable = false)
    private VehicleEntity vehicle;

    @Column(name = "image_url", nullable = false, length = 2048)
    private String url;

    @Column(name = "alt_text", nullable = false, length = 255)
    private String altText;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    protected VehicleImageEntity() {
    }

    public VehicleImageEntity(VehicleEntity vehicle, String url, String altText, int sortOrder) {
        this.vehicle = vehicle;
        this.url = url;
        this.altText = altText;
        this.sortOrder = sortOrder;
    }

    public String getUrl() {
        return url;
    }

    public String getAltText() {
        return altText;
    }

    public int getSortOrder() {
        return sortOrder;
    }
}
