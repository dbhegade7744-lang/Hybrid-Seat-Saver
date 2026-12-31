package com.seatsaver.service;

import com.seatsaver.dto.Dtos.*;
import com.seatsaver.model.*;
import com.seatsaver.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.TextStyle;
import java.util.*;

@Service
public class FloorPlanService {

    private final FloorRepository floorRepository;
    private final FloorPlanRepository floorPlanRepository;
    private final BookingRepository bookingRepository;
    private final DeskRepository deskRepository;
    private final BookingService bookingService;
    private final ConfigService configService;

    public FloorPlanService(FloorRepository floorRepository,
                            FloorPlanRepository floorPlanRepository,
                            BookingRepository bookingRepository,
                            DeskRepository deskRepository,
                            BookingService bookingService,
                            ConfigService configService) {
        this.floorRepository = floorRepository;
        this.floorPlanRepository = floorPlanRepository;
        this.bookingRepository = bookingRepository;
        this.deskRepository = deskRepository;
        this.bookingService = bookingService;
        this.configService = configService;
    }

    public ManagerDailySummaryDto getDailySummary(LocalDate date) {
        CostConfig cfg = configService.getConfig();
        List<FloorSummaryDto> floorSummaries = bookingService.getFloorSummaries(date);
        List<Booking> allDayBookings = bookingRepository.findByBookingDateOrderByDeskDeskNumberAsc(date);

        long totalSeats = deskRepository.countByActiveTrue();
        long bookedPending = allDayBookings.stream().filter(b -> b.getStatus() == Booking.Status.BOOKED).count();
        long checkedIn = allDayBookings.stream().filter(b -> b.getStatus() == Booking.Status.CHECKED_IN || b.getStatus() == Booking.Status.COMPLETED).count();
        long cancelled = allDayBookings.stream().filter(b -> b.getStatus() == Booking.Status.CANCELLED).count();
        long autoCancelled = allDayBookings.stream().filter(b -> b.getStatus() == Booking.Status.AUTO_CANCELLED).count();
        long comingCount = bookedPending + checkedIn;

        long openFloors = floorSummaries.stream().filter(FloorSummaryDto::isOpen).count();
        long closedFloors = floorSummaries.size() - openFloors;
        double dailySavings = floorSummaries.stream()
                .filter(f -> !f.isOpen())
                .mapToDouble(FloorSummaryDto::totalDailyCost)
                .sum();

        int seatsPerFloor = floorSummaries.isEmpty() ? 25 : floorSummaries.get(0).totalSeats();
        long recommendedOpen = Math.max(1, (long) Math.ceil((double) Math.max(1, comingCount) / seatsPerFloor));
        recommendedOpen = Math.min(floorSummaries.size(), recommendedOpen);

        String recommendationText;
        if (comingCount == 0) {
            recommendationText = "No bookings yet for " + date + ". Keep only Floor 1 open on standby until demand rises.";
        } else if (openFloors > recommendedOpen) {
            long extraFloors = openFloors - recommendedOpen;
            double extraSaving = extraFloors * (cfg.getAcCostPerFloorDay() + cfg.getLightCostPerFloorDay() + cfg.getHousekeepingCostPerFloorDay());
            recommendationText = String.format(
                    "%d employees expected — only %d of %d floor(s) needed. Closing %d extra floor(s) saves an additional %s%.0f today in AC & lighting.",
                    comingCount, recommendedOpen, floorSummaries.size(), extraFloors, cfg.getCurrencySymbol(), extraSaving
            );
        } else if (openFloors < recommendedOpen) {
            recommendationText = String.format(
                    "High demand (%d employees). Recommend opening %d floor(s) so everyone gets a seat comfortably.",
                    comingCount, recommendedOpen
            );
        } else {
            recommendationText = String.format(
                    "Floor plan is optimal for %d employees across %d open floor(s), saving %s%.0f today.",
                    comingCount, openFloors, cfg.getCurrencySymbol(), dailySavings
            );
        }

        // 7-day forecast starting from selected date - 1 or today
        LocalDate startForecast = LocalDate.now();
        List<DailyForecastDto> forecast = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            LocalDate d = startForecast.plusDays(i);
            long exp = bookingRepository.countByBookingDateAndStatusIn(d, List.of(
                    Booking.Status.BOOKED, Booking.Status.CHECKED_IN, Booking.Status.COMPLETED
            ));
            long ci = bookingRepository.countByBookingDateAndStatusIn(d, List.of(
                    Booking.Status.CHECKED_IN, Booking.Status.COMPLETED
            ));
            List<FloorSummaryDto> df = bookingService.getFloorSummaries(d);
            long op = df.stream().filter(FloorSummaryDto::isOpen).count();
            long activeSeats = df.stream().filter(FloorSummaryDto::isOpen).mapToLong(FloorSummaryDto::totalSeats).sum();
            double sav = df.stream().filter(f -> !f.isOpen()).mapToDouble(FloorSummaryDto::totalDailyCost).sum();
            String label = d.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH) + " " + d.getDayOfMonth();
            forecast.add(new DailyForecastDto(d, label, exp, ci, op, df.size(), activeSeats, sav));
        }

        List<BookingDto> bookingDtos = allDayBookings.stream()
                .map(b -> bookingService.toDto(b, cfg.getNoShowGraceMinutes()))
                .toList();

        return new ManagerDailySummaryDto(
                date,
                totalSeats,
                comingCount,
                bookedPending,
                checkedIn,
                cancelled,
                autoCancelled,
                openFloors,
                closedFloors,
                recommendedOpen,
                dailySavings,
                recommendationText,
                cfg.getNoShowGraceMinutes(),
                cfg.getCurrencySymbol(),
                floorSummaries,
                forecast,
                bookingDtos
        );
    }

    @Transactional
    public FloorSummaryDto updateFloorPlan(UpdateFloorPlanRequest req, User manager) {
        Floor floor = floorRepository.findById(req.floorId())
                .orElseThrow(() -> new NoSuchElementException("Floor not found."));

        // If closing a floor, ensure no employees have checked in there today
        if (Boolean.FALSE.equals(req.isOpen())) {
            long checkedIn = bookingRepository.countByBookingDateAndDeskFloorIdAndStatusIn(
                    req.planDate(), floor.getId(), List.of(Booking.Status.CHECKED_IN)
            );
            if (checkedIn > 0) {
                throw new IllegalStateException(
                        "Cannot power off " + floor.getName() + " — " + checkedIn + " employee(s) are already checked in."
                );
            }
            long totalFloors = floorRepository.count();
            long currentlyClosed = floorPlanRepository.findByPlanDateOrderByFloorFloorNumberAsc(req.planDate())
                    .stream().filter(fp -> Boolean.FALSE.equals(fp.getIsOpen()) && !fp.getFloor().getId().equals(floor.getId()))
                    .count();
            if (currentlyClosed >= totalFloors - 1) {
                throw new IllegalStateException("At least one floor must remain open for operations.");
            }
        }

        FloorPlan fp = floorPlanRepository.findByFloorIdAndPlanDate(floor.getId(), req.planDate())
                .orElse(new FloorPlan(floor, req.planDate(), req.isOpen(), manager.getName(), ""));

        fp.setIsOpen(req.isOpen());
        fp.setDecidedByName(manager.getName());
        fp.setNotes(req.notes() != null ? req.notes().trim() : (req.isOpen() ? "Opened for hybrid occupancy" : "AC & lights switched OFF to save cost"));
        fp.setUpdatedAt(LocalDateTime.now());
        floorPlanRepository.save(fp);

        return bookingService.getFloorSummaries(req.planDate()).stream()
                .filter(f -> f.id().equals(floor.getId()))
                .findFirst()
                .orElseThrow();
    }
}
