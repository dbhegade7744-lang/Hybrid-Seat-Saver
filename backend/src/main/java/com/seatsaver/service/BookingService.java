package com.seatsaver.service;

import com.seatsaver.dto.Dtos.*;
import com.seatsaver.model.*;
import com.seatsaver.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class BookingService {

    private static final Logger log = LoggerFactory.getLogger(BookingService.class);
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
    public static final List<Booking.Status> ACTIVE_STATUSES = List.of(Booking.Status.BOOKED, Booking.Status.CHECKED_IN);

    private final BookingRepository bookingRepository;
    private final DeskRepository deskRepository;
    private final FloorRepository floorRepository;
    private final FloorPlanRepository floorPlanRepository;
    private final ConfigService configService;

    public BookingService(BookingRepository bookingRepository,
                          DeskRepository deskRepository,
                          FloorRepository floorRepository,
                          FloorPlanRepository floorPlanRepository,
                          ConfigService configService) {
        this.bookingRepository = bookingRepository;
        this.deskRepository = deskRepository;
        this.floorRepository = floorRepository;
        this.floorPlanRepository = floorPlanRepository;
        this.configService = configService;
    }

    public List<FloorSummaryDto> getFloorSummaries(LocalDate date) {
        List<Floor> floors = floorRepository.findAllByOrderByFloorNumberAsc();
        List<FloorPlan> plans = floorPlanRepository.findByPlanDateOrderByFloorFloorNumberAsc(date);
        Map<Long, FloorPlan> planByFloor = new HashMap<>();
        for (FloorPlan fp : plans) {
            planByFloor.put(fp.getFloor().getId(), fp);
        }

        List<Booking> activeBookings = bookingRepository.findByBookingDateAndStatusIn(date, ACTIVE_STATUSES);
        Map<Long, Long> bookedByFloor = new HashMap<>();
        Map<Long, Long> checkedInByFloor = new HashMap<>();
        for (Booking b : activeBookings) {
            Long fid = b.getDesk().getFloor().getId();
            if (b.getStatus() == Booking.Status.CHECKED_IN) {
                checkedInByFloor.merge(fid, 1L, Long::sum);
            } else {
                bookedByFloor.merge(fid, 1L, Long::sum);
            }
        }

        List<FloorSummaryDto> result = new ArrayList<>();
        for (Floor f : floors) {
            FloorPlan fp = planByFloor.get(f.getId());
            boolean isOpen = fp == null || Boolean.TRUE.equals(fp.getIsOpen());
            long booked = bookedByFloor.getOrDefault(f.getId(), 0L);
            long checkedIn = checkedInByFloor.getOrDefault(f.getId(), 0L);
            long available = isOpen ? Math.max(0, f.getTotalSeats() - booked - checkedIn) : 0;

            result.add(new FloorSummaryDto(
                    f.getId(),
                    f.getFloorNumber(),
                    f.getName(),
                    f.getZoneCode(),
                    f.getDescription(),
                    f.getTotalSeats(),
                    isOpen,
                    booked,
                    checkedIn,
                    available,
                    f.getAcCostPerDay(),
                    f.getLightCostPerDay(),
                    f.getHousekeepingCostPerDay(),
                    f.getTotalDailyOperatingCost(),
                    fp != null ? fp.getDecidedByName() : "System default",
                    fp != null ? fp.getNotes() : ""
            ));
        }
        return result;
    }

    public List<DeskAvailabilityDto> getDeskAvailability(LocalDate date, Long floorId, User currentUser) {
        List<Desk> desks = (floorId != null)
                ? deskRepository.findByFloorIdOrderByRowIndexAscColIndexAsc(floorId)
                : deskRepository.findAllByOrderByFloorFloorNumberAscRowIndexAscColIndexAsc();

        Map<Long, Boolean> floorOpenMap = new HashMap<>();
        for (FloorPlan fp : floorPlanRepository.findByPlanDateOrderByFloorFloorNumberAsc(date)) {
            floorOpenMap.put(fp.getFloor().getId(), Boolean.TRUE.equals(fp.getIsOpen()));
        }

        Map<Long, Booking> activeByDesk = new HashMap<>();
        for (Booking b : bookingRepository.findByBookingDateAndStatusIn(date, ACTIVE_STATUSES)) {
            activeByDesk.put(b.getDesk().getId(), b);
        }

        int grace = configService.getConfig().getNoShowGraceMinutes();
        List<DeskAvailabilityDto> out = new ArrayList<>();
        for (Desk d : desks) {
            boolean isOpen = floorOpenMap.getOrDefault(d.getFloor().getId(), true);
            Booking b = activeByDesk.get(d.getId());
            String status;
            if (!isOpen && b == null) {
                status = "FLOOR_CLOSED";
            } else if (b != null) {
                if (currentUser != null && b.getUser().getId().equals(currentUser.getId())) {
                    status = b.getStatus() == Booking.Status.CHECKED_IN ? "CHECKED_IN" : "YOUR_BOOKING";
                } else {
                    status = b.getStatus() == Booking.Status.CHECKED_IN ? "CHECKED_IN" : "BOOKED";
                }
            } else {
                status = "AVAILABLE";
            }

            String deadline = b != null
                    ? LocalDateTime.of(b.getBookingDate(), b.getStartTime()).plusMinutes(grace).toString()
                    : null;

            out.add(new DeskAvailabilityDto(
                    d.getId(),
                    d.getDeskNumber(),
                    d.getFloor().getId(),
                    d.getFloor().getFloorNumber(),
                    d.getFloor().getName(),
                    d.getRowIndex(),
                    d.getColIndex(),
                    d.getZoneLabel(),
                    d.getAmenities(),
                    status,
                    b != null ? b.getId() : null,
                    b != null ? b.getUser().getName() : null,
                    b != null ? b.getUser().getDepartment() : null,
                    b != null ? b.getStartTime().format(TIME_FMT) : null,
                    b != null ? b.getEndTime().format(TIME_FMT) : null,
                    deadline
            ));
        }
        return out;
    }

    @Transactional
    public BookingDto bookDesk(CreateBookingRequest req, User user) {
        if (req.bookingDate().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Cannot book a desk for a past date.");
        }

        Desk desk = deskRepository.findById(req.deskId())
                .orElseThrow(() -> new NoSuchElementException("Desk not found."));

        // Prevent booking on a floor closed by manager to save AC & lights
        Optional<FloorPlan> fpOpt = floorPlanRepository.findByFloorIdAndPlanDate(desk.getFloor().getId(), req.bookingDate());
        if (fpOpt.isPresent() && Boolean.FALSE.equals(fpOpt.get().getIsOpen())) {
            throw new IllegalStateException(
                    desk.getFloor().getName() + " is closed on " + req.bookingDate()
                            + " to save AC & lighting power. Please pick a desk on an open floor."
            );
        }

        // One active seat per employee per date
        Optional<Booking> existingUserBooking = bookingRepository.findFirstByUserIdAndBookingDateAndStatusIn(
                user.getId(), req.bookingDate(), ACTIVE_STATUSES
        );
        if (existingUserBooking.isPresent()) {
            throw new IllegalStateException(
                    "You already have seat " + existingUserBooking.get().getDesk().getDeskNumber()
                            + " booked for " + req.bookingDate() + ". Cancel it first to switch seats."
            );
        }

        // Prevent double booking
        Optional<Booking> existingDeskBooking = bookingRepository.findFirstByDeskIdAndBookingDateAndStatusIn(
                desk.getId(), req.bookingDate(), ACTIVE_STATUSES
        );
        if (existingDeskBooking.isPresent()) {
            throw new IllegalStateException("Desk " + desk.getDeskNumber() + " is already booked for " + req.bookingDate() + ".");
        }

        LocalTime start = req.startTime() != null ? req.startTime() : LocalTime.of(9, 30);
        LocalTime end = req.endTime() != null ? req.endTime() : LocalTime.of(18, 30);
        if (!end.isAfter(start)) {
            throw new IllegalArgumentException("End time must be after start time.");
        }

        // If booking for today with a default start time already passed by > grace, start now so user gets a real 30-min check-in window
        if (req.bookingDate().equals(LocalDate.now())) {
            int grace = configService.getConfig().getNoShowGraceMinutes();
            LocalDateTime deadline = LocalDateTime.of(req.bookingDate(), start).plusMinutes(grace);
            if (deadline.isBefore(LocalDateTime.now())) {
                start = LocalTime.now().withSecond(0).withNano(0);
                if (!end.isAfter(start)) {
                    end = LocalTime.of(23, 59);
                }
            }
        }

        Booking booking = new Booking(user, desk, req.bookingDate(), start, end);
        booking = bookingRepository.save(booking);
        return toDto(booking, configService.getConfig().getNoShowGraceMinutes());
    }

    public List<BookingDto> getMyBookings(User user) {
        int grace = configService.getConfig().getNoShowGraceMinutes();
        return bookingRepository.findByUserIdOrderByBookingDateDescStartTimeDesc(user.getId())
                .stream()
                .map(b -> toDto(b, grace))
                .toList();
    }

    @Transactional
    public BookingDto checkIn(Long bookingId, User user) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new NoSuchElementException("Booking not found."));

        boolean isOwner = booking.getUser().getId().equals(user.getId());
        boolean isPrivileged = user.getRole() == User.Role.MANAGER || user.getRole() == User.Role.ADMIN;
        if (!isOwner && !isPrivileged) {
            throw new IllegalStateException("You can only check in to your own booking.");
        }
        if (booking.getStatus() == Booking.Status.CHECKED_IN) {
            throw new IllegalStateException("Already checked in to desk " + booking.getDesk().getDeskNumber() + ".");
        }
        if (booking.getStatus() != Booking.Status.BOOKED) {
            throw new IllegalStateException("Cannot check in. Booking status is " + booking.getStatus().name() + ".");
        }

        int grace = configService.getConfig().getNoShowGraceMinutes();
        LocalDateTime deadline = LocalDateTime.of(booking.getBookingDate(), booking.getStartTime()).plusMinutes(grace);
        if (LocalDateTime.now().isAfter(deadline)) {
            booking.setStatus(Booking.Status.AUTO_CANCELLED);
            booking.setCancelledAt(LocalDateTime.now());
            booking.setCancellationReason("Auto-cancelled: missed " + grace + "-minute check-in window.");
            bookingRepository.save(booking);
            throw new IllegalStateException("Check-in window (" + grace + " mins) expired. Seat "
                    + booking.getDesk().getDeskNumber() + " has been auto-cancelled for others.");
        }

        booking.setStatus(Booking.Status.CHECKED_IN);
        booking.setCheckInTime(LocalDateTime.now());
        booking = bookingRepository.save(booking);
        return toDto(booking, grace);
    }

    @Transactional
    public BookingDto cancelBooking(Long bookingId, User user) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new NoSuchElementException("Booking not found."));

        boolean isOwner = booking.getUser().getId().equals(user.getId());
        boolean isPrivileged = user.getRole() == User.Role.MANAGER || user.getRole() == User.Role.ADMIN;
        if (!isOwner && !isPrivileged) {
            throw new IllegalStateException("You can only cancel your own booking.");
        }
        if (booking.getStatus() == Booking.Status.CANCELLED || booking.getStatus() == Booking.Status.AUTO_CANCELLED) {
            throw new IllegalStateException("Booking is already cancelled.");
        }

        booking.setStatus(Booking.Status.CANCELLED);
        booking.setCancelledAt(LocalDateTime.now());
        booking.setCancellationReason(isOwner ? "Cancelled by employee" : "Cancelled by " + user.getRole().name().toLowerCase());
        booking = bookingRepository.save(booking);
        return toDto(booking, configService.getConfig().getNoShowGraceMinutes());
    }

    /**
     * Core SeatSaver automation: cancels any BOOKED seat whose check-in grace window
     * (default 30 minutes after startTime) has passed without check-in.
     */
    @Transactional
    public AutoCancelResultDto runAutoCancelSweep() {
        int grace = configService.getConfig().getNoShowGraceMinutes();
        LocalDateTime now = LocalDateTime.now();
        List<Booking> pending = bookingRepository.findByStatusAndBookingDateLessThanEqual(
                Booking.Status.BOOKED, LocalDate.now()
        );

        List<String> releasedDesks = new ArrayList<>();
        for (Booking b : pending) {
            LocalDateTime deadline = LocalDateTime.of(b.getBookingDate(), b.getStartTime()).plusMinutes(grace);
            if (now.isAfter(deadline)) {
                b.setStatus(Booking.Status.AUTO_CANCELLED);
                b.setCancelledAt(now);
                b.setCancellationReason("Auto-cancelled: employee did not check in within " + grace + " mins.");
                bookingRepository.save(b);
                releasedDesks.add(b.getDesk().getDeskNumber());
                log.info("Auto-cancelled booking #{} for desk {} (user {})",
                        b.getId(), b.getDesk().getDeskNumber(), b.getUser().getEmail());
            }
        }

        return new AutoCancelResultDto(releasedDesks.size(), grace, now, releasedDesks);
    }

    /**
     * Demo helper for viva/presentation: simulates an employee's existing booking being
     * 35 minutes overdue so the user can immediately watch the 30-min auto-cancel release the seat.
     */
    @Transactional
    public BookingDto simulateOverdueBooking(Long bookingId, User user) {
        int grace = configService.getConfig().getNoShowGraceMinutes();
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new NoSuchElementException("Booking not found."));
        boolean isOwner = booking.getUser().getId().equals(user.getId());
        boolean isPrivileged = user.getRole() == User.Role.MANAGER || user.getRole() == User.Role.ADMIN;
        if (!isOwner && !isPrivileged) {
            throw new IllegalStateException("Not allowed to modify this booking.");
        }
        if (booking.getStatus() != Booking.Status.BOOKED) {
            throw new IllegalStateException("Only a pending BOOKED seat can be simulated as overdue.");
        }

        LocalDateTime simulatedStart = LocalDateTime.now().minusMinutes(grace + 5);
        booking.setBookingDate(simulatedStart.toLocalDate());
        booking.setStartTime(simulatedStart.toLocalTime().withSecond(0).withNano(0));
        booking.setEndTime(LocalTime.of(23, 59));
        booking = bookingRepository.save(booking);
        return toDto(booking, grace);
    }

    public BookingDto toDto(Booking b, int graceMinutes) {
        LocalDateTime deadline = LocalDateTime.of(b.getBookingDate(), b.getStartTime()).plusMinutes(graceMinutes);
        return new BookingDto(
                b.getId(),
                b.getUser().getId(),
                b.getUser().getName(),
                b.getUser().getEmail(),
                b.getUser().getDepartment(),
                b.getUser().getEmployeeCode(),
                b.getDesk().getId(),
                b.getDesk().getDeskNumber(),
                b.getDesk().getFloor().getId(),
                b.getDesk().getFloor().getFloorNumber(),
                b.getDesk().getFloor().getName(),
                b.getDesk().getZoneLabel(),
                b.getDesk().getAmenities(),
                b.getBookingDate(),
                b.getStartTime().format(TIME_FMT),
                b.getEndTime().format(TIME_FMT),
                b.getStatus().name(),
                b.getCheckInTime(),
                deadline,
                b.getCreatedAt(),
                b.getCancelledAt(),
                b.getCancellationReason()
        );
    }
}
