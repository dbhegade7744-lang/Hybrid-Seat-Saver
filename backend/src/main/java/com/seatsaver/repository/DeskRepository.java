package com.seatsaver.repository;

import com.seatsaver.model.Desk;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface DeskRepository extends JpaRepository<Desk, Long> {
    List<Desk> findByFloorIdOrderByRowIndexAscColIndexAsc(Long floorId);
    List<Desk> findAllByOrderByFloorFloorNumberAscRowIndexAscColIndexAsc();
    Optional<Desk> findByDeskNumber(String deskNumber);
    long countByFloorIdAndActiveTrue(Long floorId);
    long countByActiveTrue();
}
