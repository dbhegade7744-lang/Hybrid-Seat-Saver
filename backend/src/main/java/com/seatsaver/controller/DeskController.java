package com.seatsaver.controller;

import com.seatsaver.dto.Dtos.DeskAvailabilityDto;
import com.seatsaver.dto.Dtos.FloorSummaryDto;
import com.seatsaver.model.User;
import com.seatsaver.service.BookingService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api")
public class DeskController {

    private final BookingService bookingService;

    public DeskController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @GetMapping("/floors")
    public List<FloorSummaryDto> getFloors(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return bookingService.getFloorSummaries(date != null ? date : LocalDate.now());
    }

    @GetMapping("/desks/availability")
    public List<DeskAvailabilityDto> getDeskAvailability(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long floorId,
            @AuthenticationPrincipal User user
    ) {
        return bookingService.getDeskAvailability(date != null ? date : LocalDate.now(), floorId, user);
    }
}
