package com.seatsaver.controller;

import com.seatsaver.dto.Dtos.*;
import com.seatsaver.model.User;
import com.seatsaver.service.FloorPlanService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/manager")
public class ManagerController {

    private final FloorPlanService floorPlanService;

    public ManagerController(FloorPlanService floorPlanService) {
        this.floorPlanService = floorPlanService;
    }

    @GetMapping("/daily-summary")
    public ManagerDailySummaryDto getDailySummary(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return floorPlanService.getDailySummary(date != null ? date : LocalDate.now());
    }

    @PutMapping("/floor-plans")
    public FloorSummaryDto updateFloorPlan(
            @Valid @RequestBody UpdateFloorPlanRequest request,
            @AuthenticationPrincipal User manager
    ) {
        return floorPlanService.updateFloorPlan(request, manager);
    }
}
