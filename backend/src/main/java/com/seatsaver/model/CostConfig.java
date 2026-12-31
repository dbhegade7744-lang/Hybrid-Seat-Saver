package com.seatsaver.model;

import jakarta.persistence.*;

@Entity
@Table(name = "cost_configs")
public class CostConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 8)
    private String currencySymbol = "₹";

    @Column(nullable = false)
    private Double monthlySeatLeaseCost = 4500.0;

    @Column(nullable = false)
    private Double acCostPerFloorDay = 1800.0;

    @Column(nullable = false)
    private Double lightCostPerFloorDay = 650.0;

    @Column(nullable = false)
    private Double housekeepingCostPerFloorDay = 450.0;

    @Column(nullable = false)
    private Integer noShowGraceMinutes = 30;

    @Column(nullable = false)
    private Integer workingDaysPerMonth = 22;

    @Column(nullable = false)
    private Double co2KgPerFloorDaySaved = 18.5;

    public CostConfig() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCurrencySymbol() { return currencySymbol; }
    public void setCurrencySymbol(String currencySymbol) { this.currencySymbol = currencySymbol; }
    public Double getMonthlySeatLeaseCost() { return monthlySeatLeaseCost; }
    public void setMonthlySeatLeaseCost(Double monthlySeatLeaseCost) { this.monthlySeatLeaseCost = monthlySeatLeaseCost; }
    public Double getAcCostPerFloorDay() { return acCostPerFloorDay; }
    public void setAcCostPerFloorDay(Double acCostPerFloorDay) { this.acCostPerFloorDay = acCostPerFloorDay; }
    public Double getLightCostPerFloorDay() { return lightCostPerFloorDay; }
    public void setLightCostPerFloorDay(Double lightCostPerFloorDay) { this.lightCostPerFloorDay = lightCostPerFloorDay; }
    public Double getHousekeepingCostPerFloorDay() { return housekeepingCostPerFloorDay; }
    public void setHousekeepingCostPerFloorDay(Double housekeepingCostPerFloorDay) { this.housekeepingCostPerFloorDay = housekeepingCostPerFloorDay; }
    public Integer getNoShowGraceMinutes() { return noShowGraceMinutes; }
    public void setNoShowGraceMinutes(Integer noShowGraceMinutes) { this.noShowGraceMinutes = noShowGraceMinutes; }
    public Integer getWorkingDaysPerMonth() { return workingDaysPerMonth; }
    public void setWorkingDaysPerMonth(Integer workingDaysPerMonth) { this.workingDaysPerMonth = workingDaysPerMonth; }
    public Double getCo2KgPerFloorDaySaved() { return co2KgPerFloorDaySaved; }
    public void setCo2KgPerFloorDaySaved(Double co2KgPerFloorDaySaved) { this.co2KgPerFloorDaySaved = co2KgPerFloorDaySaved; }
}
