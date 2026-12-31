package com.seatsaver.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class AutoCancelScheduler {

    private final BookingService bookingService;

    public AutoCancelScheduler(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    /**
     * Runs every 30 seconds to release seats whose 30-minute check-in window has elapsed.
     */
    @Scheduled(fixedRate = 30000, initialDelay = 15000)
    public void sweepExpiredBookings() {
        bookingService.runAutoCancelSweep();
    }
}
