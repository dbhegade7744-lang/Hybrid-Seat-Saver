package com.seatsaver.repository;

import com.seatsaver.model.Floor;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface FloorRepository extends JpaRepository<Floor, Long> {
    List<Floor> findAllByOrderByFloorNumberAsc();
    Optional<Floor> findByFloorNumber(Integer floorNumber);
}
