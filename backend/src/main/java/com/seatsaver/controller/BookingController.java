package com.seatsaver.controller;

import com.seatsaver.dto.Dtos.*;
import com.seatsaver.model.User;
import com.seatsaver.service.BookingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping
    public ResponseEntity<BookingDto> createBooking(
            @Valid @RequestBody CreateBookingRequest request,
            @AuthenticationPrincipal User user
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(bookingService.bookDesk(request, user));
    }

    @GetMapping("/my")
    public List<BookingDto> myBookings(@AuthenticationPrincipal User user) {
        return bookingService.getMyBookings(user);
    }

    @PostMapping("/{id}/check-in")
    public BookingDto checkIn(@PathVariable Long id, @AuthenticationPrincipal User user) {
        return bookingService.checkIn(id, user);
    }

    @PostMapping("/{id}/cancel")
    public BookingDto cancel(@PathVariable Long id, @AuthenticationPrincipal User user) {
        return bookingService.cancelBooking(id, user);
    }

    @PostMapping("/{id}/simulate-overdue")
    public BookingDto simulateOverdue(@PathVariable Long id, @AuthenticationPrincipal User user) {
        return bookingService.simulateOverdueBooking(id, user);
    }

    @PostMapping("/trigger-auto-cancel")
    public AutoCancelResultDto triggerAutoCancel() {
        return bookingService.runAutoCancelSweep();
    }
}
