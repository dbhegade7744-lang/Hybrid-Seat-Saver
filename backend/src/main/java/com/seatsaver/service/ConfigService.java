package com.seatsaver.service;

import com.seatsaver.dto.Dtos.UpdateCostConfigRequest;
import com.seatsaver.model.CostConfig;
import com.seatsaver.model.Floor;
import com.seatsaver.repository.CostConfigRepository;
import com.seatsaver.repository.FloorRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ConfigService {

    private final CostConfigRepository costConfigRepository;
    private final FloorRepository floorRepository;

    @Value("${seatsaver.booking.grace-minutes:30}")
    private int defaultGraceMinutes;

    public ConfigService(CostConfigRepository costConfigRepository, FloorRepository floorRepository) {
        this.costConfigRepository = costConfigRepository;
        this.floorRepository = floorRepository;
    }

    public CostConfig getConfig() {
        return costConfigRepository.findAll().stream().findFirst().orElseGet(() -> {
            CostConfig cfg = new CostConfig();
            cfg.setNoShowGraceMinutes(defaultGraceMinutes);
            return costConfigRepository.save(cfg);
        });
    }

    @Transactional
    public CostConfig updateConfig(UpdateCostConfigRequest req) {
        CostConfig cfg = getConfig();
        if (req.currencySymbol() != null && !req.currencySymbol().isBlank()) {
            cfg.setCurrencySymbol(req.currencySymbol().trim());
        }
        if (req.monthlySeatLeaseCost() != null && req.monthlySeatLeaseCost() >= 0) {
            cfg.setMonthlySeatLeaseCost(req.monthlySeatLeaseCost());
        }
        if (req.acCostPerFloorDay() != null && req.acCostPerFloorDay() >= 0) {
            cfg.setAcCostPerFloorDay(req.acCostPerFloorDay());
        }
        if (req.lightCostPerFloorDay() != null && req.lightCostPerFloorDay() >= 0) {
            cfg.setLightCostPerFloorDay(req.lightCostPerFloorDay());
        }
        if (req.housekeepingCostPerFloorDay() != null && req.housekeepingCostPerFloorDay() >= 0) {
            cfg.setHousekeepingCostPerFloorDay(req.housekeepingCostPerFloorDay());
        }
        if (req.noShowGraceMinutes() != null && req.noShowGraceMinutes() >= 5 && req.noShowGraceMinutes() <= 180) {
            cfg.setNoShowGraceMinutes(req.noShowGraceMinutes());
        }
        if (req.workingDaysPerMonth() != null && req.workingDaysPerMonth() >= 1 && req.workingDaysPerMonth() <= 31) {
            cfg.setWorkingDaysPerMonth(req.workingDaysPerMonth());
        }
        if (req.co2KgPerFloorDaySaved() != null && req.co2KgPerFloorDaySaved() >= 0) {
            cfg.setCo2KgPerFloorDaySaved(req.co2KgPerFloorDaySaved());
        }
        CostConfig saved = costConfigRepository.save(cfg);

        // Keep floor utility rates synchronized with updated baseline
        List<Floor> floors = floorRepository.findAll();
        for (Floor f : floors) {
            f.setAcCostPerDay(saved.getAcCostPerFloorDay());
            f.setLightCostPerDay(saved.getLightCostPerFloorDay());
            f.setHousekeepingCostPerDay(saved.getHousekeepingCostPerFloorDay());
        }
        floorRepository.saveAll(floors);

        return saved;
    }
}
