package com.seatsaver.repository;

import com.seatsaver.model.CostConfig;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CostConfigRepository extends JpaRepository<CostConfig, Long> {
}
