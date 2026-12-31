package com.seatsaver.model;

import jakarta.persistence.*;

@Entity
@Table(name = "floors")
public class Floor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private Integer floorNumber;

    @Column(nullable = false, length = 80)
    private String name;

    @Column(nullable = false, length = 20)
    private String zoneCode;

    @Column(nullable = false, length = 160)
    private String description;

    @Column(nullable = false)
    private Integer totalSeats;

    @Column(nullable = false)
    private Double acCostPerDay;

    @Column(nullable = false)
    private Double lightCostPerDay;

    @Column(nullable = false)
    private Double housekeepingCostPerDay;

    public Floor() {}

    public Floor(Integer floorNumber, String name, String zoneCode, String description,
                 Integer totalSeats, Double acCostPerDay, Double lightCostPerDay, Double housekeepingCostPerDay) {
        this.floorNumber = floorNumber;
        this.name = name;
        this.zoneCode = zoneCode;
        this.description = description;
        this.totalSeats = totalSeats;
        this.acCostPerDay = acCostPerDay;
        this.lightCostPerDay = lightCostPerDay;
        this.housekeepingCostPerDay = housekeepingCostPerDay;
    }

    public double getTotalDailyOperatingCost() {
        return acCostPerDay + lightCostPerDay + housekeepingCostPerDay;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Integer getFloorNumber() { return floorNumber; }
    public void setFloorNumber(Integer floorNumber) { this.floorNumber = floorNumber; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getZoneCode() { return zoneCode; }
    public void setZoneCode(String zoneCode) { this.zoneCode = zoneCode; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Integer getTotalSeats() { return totalSeats; }
    public void setTotalSeats(Integer totalSeats) { this.totalSeats = totalSeats; }
    public Double getAcCostPerDay() { return acCostPerDay; }
    public void setAcCostPerDay(Double acCostPerDay) { this.acCostPerDay = acCostPerDay; }
    public Double getLightCostPerDay() { return lightCostPerDay; }
    public void setLightCostPerDay(Double lightCostPerDay) { this.lightCostPerDay = lightCostPerDay; }
    public Double getHousekeepingCostPerDay() { return housekeepingCostPerDay; }
    public void setHousekeepingCostPerDay(Double housekeepingCostPerDay) { this.housekeepingCostPerDay = housekeepingCostPerDay; }
}
