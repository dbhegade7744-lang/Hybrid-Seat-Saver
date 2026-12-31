package com.seatsaver.repository;

import com.seatsaver.model.FloorPlan;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface FloorPlanRepository extends JpaRepository<FloorPlan, Long> {
    Optional<FloorPlan> findByFloorIdAndPlanDate(Long floorId, LocalDate planDate);
    List<FloorPlan> findByPlanDateOrderByFloorFloorNumberAsc(LocalDate planDate);
    List<FloorPlan> findByPlanDateBetween(LocalDate startDate, LocalDate endDate);
}
