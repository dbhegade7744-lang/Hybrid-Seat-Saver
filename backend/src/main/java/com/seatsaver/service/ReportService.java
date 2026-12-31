package com.seatsaver.service;

import com.seatsaver.dto.Dtos.*;
import com.seatsaver.model.*;
import com.seatsaver.repository.*;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.*;

@Service
public class ReportService {

    private final FloorRepository floorRepository;
    private final FloorPlanRepository floorPlanRepository;
    private final BookingRepository bookingRepository;
    private final DeskRepository deskRepository;
    private final ConfigService configService;

    public ReportService(FloorRepository floorRepository,
                         FloorPlanRepository floorPlanRepository,
                         BookingRepository bookingRepository,
                         DeskRepository deskRepository,
                         ConfigService configService) {
        this.floorRepository = floorRepository;
        this.floorPlanRepository = floorPlanRepository;
        this.bookingRepository = bookingRepository;
        this.deskRepository = deskRepository;
        this.configService = configService;
    }

    public MonthlyReportDto generateMonthlyReport(int year, int month) {
        CostConfig cfg = configService.getConfig();
        YearMonth ym = YearMonth.of(year, month);
        LocalDate start = ym.atDay(1);
        LocalDate end = ym.atEndOfMonth();

        List<Floor> floors = floorRepository.findAllByOrderByFloorNumberAsc();
        long totalCapacitySeats = deskRepository.countByActiveTrue();
        List<Booking> monthBookings = bookingRepository.findByBookingDateBetween(start, end);
        List<FloorPlan> monthPlans = floorPlanRepository.findByPlanDateBetween(start, end);

        Map<LocalDate, Map<Long, Boolean>> planOpenMap = new HashMap<>();
        for (FloorPlan fp : monthPlans) {
            planOpenMap.computeIfAbsent(fp.getPlanDate(), k -> new HashMap<>())
                    .put(fp.getFloor().getId(), Boolean.TRUE.equals(fp.getIsOpen()));
        }

        Map<LocalDate, List<Booking>> bookingsByDay = new HashMap<>();
        for (Booking b : monthBookings) {
            bookingsByDay.computeIfAbsent(b.getBookingDate(), k -> new ArrayList<>()).add(b);
        }

        double baselineUtility = 0;
        double totalAcSaved = 0;
        double totalLightSaved = 0;
        double totalHousekeepingSaved = 0;
        long totalFloorDaysClosed = 0;
        int workingDaysRecorded = 0;
        long attendanceSum = 0;

        List<DailySavingsPointDto> dailyTrend = new ArrayList<>();
        LocalDate cursor = start;
        LocalDate today = LocalDate.now();
        LocalDate cutoff = end.isAfter(today) ? today : end;

        while (!cursor.isAfter(cutoff)) {
            boolean isWeekend = cursor.getDayOfWeek() == DayOfWeek.SATURDAY || cursor.getDayOfWeek() == DayOfWeek.SUNDAY;
            boolean hasData = bookingsByDay.containsKey(cursor) || planOpenMap.containsKey(cursor);
            if (!isWeekend || hasData) {
                workingDaysRecorded++;
                List<Booking> dayBookings = bookingsByDay.getOrDefault(cursor, List.of());
                long attendance = dayBookings.stream()
                        .filter(b -> b.getStatus() == Booking.Status.CHECKED_IN
                                || b.getStatus() == Booking.Status.COMPLETED
                                || b.getStatus() == Booking.Status.BOOKED)
                        .count();
                attendanceSum += attendance;

                Map<Long, Boolean> dayOpen = planOpenMap.getOrDefault(cursor, Map.of());
                double dayAcSaved = 0;
                double dayLightSaved = 0;
                double dayHkSaved = 0;
                long closedCount = 0;

                for (Floor f : floors) {
                    baselineUtility += f.getTotalDailyOperatingCost();
                    boolean isOpen = dayOpen.getOrDefault(f.getId(), true);
                    if (!isOpen) {
                        closedCount++;
                        totalFloorDaysClosed++;
                        dayAcSaved += f.getAcCostPerDay();
                        dayLightSaved += f.getLightCostPerDay();
                        dayHkSaved += f.getHousekeepingCostPerDay();
                    }
                }

                totalAcSaved += dayAcSaved;
                totalLightSaved += dayLightSaved;
                totalHousekeepingSaved += dayHkSaved;

                String label = cursor.getDayOfMonth() + " " + cursor.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH);
                dailyTrend.add(new DailySavingsPointDto(
                        cursor,
                        label,
                        attendance,
                        closedCount,
                        round2(dayAcSaved),
                        round2(dayLightSaved),
                        round2(dayHkSaved),
                        round2(dayAcSaved + dayLightSaved + dayHkSaved)
                ));
            }
            cursor = cursor.plusDays(1);
        }

        double totalUtilitySaved = totalAcSaved + totalLightSaved + totalHousekeepingSaved;
        double actualUtilityCost = Math.max(0, baselineUtility - totalUtilitySaved);
        double avgAttendance = workingDaysRecorded == 0 ? 0 : (double) attendanceSum / workingDaysRecorded;
        double utilizationPercent = totalCapacitySeats == 0 ? 0 : (avgAttendance / totalCapacitySeats) * 100.0;

        // Right-sizing seat lease estimate: keep peak buffer of +15% over average attendance (capped at total capacity)
        double recommendedSeats = Math.min(totalCapacitySeats, Math.ceil(avgAttendance * 1.15));
        double unusedSeats = Math.max(0, totalCapacitySeats - recommendedSeats);
        double optimizedSeatLeaseSavings = workingDaysRecorded > 0
                ? unusedSeats * cfg.getMonthlySeatLeaseCost() * 0.5 // Conservative 50% realizable sublease/downsize saving
                : 0;

        long totalBookings = monthBookings.size();
        long totalCheckedIn = monthBookings.stream()
                .filter(b -> b.getStatus() == Booking.Status.CHECKED_IN || b.getStatus() == Booking.Status.COMPLETED)
                .count();
        long totalAutoCancelled = monthBookings.stream()
                .filter(b -> b.getStatus() == Booking.Status.AUTO_CANCELLED)
                .count();

        // Department usage breakdown
        Map<String, List<Booking>> byDept = new TreeMap<>();
        for (Booking b : monthBookings) {
            byDept.computeIfAbsent(b.getUser().getDepartment(), k -> new ArrayList<>()).add(b);
        }
        List<DepartmentUsageDto> deptList = new ArrayList<>();
        for (var entry : byDept.entrySet()) {
            long total = entry.getValue().size();
            long ci = entry.getValue().stream()
                    .filter(b -> b.getStatus() == Booking.Status.CHECKED_IN || b.getStatus() == Booking.Status.COMPLETED)
                    .count();
            long ac = entry.getValue().stream()
                    .filter(b -> b.getStatus() == Booking.Status.AUTO_CANCELLED)
                    .count();
            double rate = total == 0 ? 0 : (double) ci / total * 100.0;
            deptList.add(new DepartmentUsageDto(entry.getKey(), total, ci, ac, round2(rate)));
        }

        String monthLabel = ym.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " " + year;
        double co2Saved = totalFloorDaysClosed * cfg.getCo2KgPerFloorDaySaved();

        return new MonthlyReportDto(
                year,
                month,
                monthLabel,
                cfg.getCurrencySymbol(),
                workingDaysRecorded,
                totalCapacitySeats,
                round2(avgAttendance),
                round2(utilizationPercent),
                round2(baselineUtility),
                round2(actualUtilityCost),
                round2(totalAcSaved),
                round2(totalLightSaved),
                round2(totalHousekeepingSaved),
                round2(totalUtilitySaved),
                round2(optimizedSeatLeaseSavings),
                round2(totalUtilitySaved + optimizedSeatLeaseSavings),
                totalFloorDaysClosed,
                totalBookings,
                totalCheckedIn,
                totalAutoCancelled,
                totalAutoCancelled,
                round2(co2Saved),
                recommendedSeats,
                dailyTrend,
                deptList
        );
    }

    public String exportMonthlyCsv(int year, int month) {
        MonthlyReportDto r = generateMonthlyReport(year, month);
        StringBuilder sb = new StringBuilder();
        sb.append("SeatSaver Monthly Money-Saved Report,").append(r.monthLabel()).append("\n");
        sb.append("Total Seats,").append(r.totalCapacitySeats()).append("\n");
        sb.append("Average Daily Attendance,").append(r.averageDailyAttendance()).append("\n");
        sb.append("Seat Utilization (%),").append(r.utilizationPercent()).append("\n");
        sb.append("Floor-Days Powered Off,").append(r.totalFloorDaysClosed()).append("\n");
        sb.append("AC Savings,").append(r.totalAcSaved()).append("\n");
        sb.append("Lighting Savings,").append(r.totalLightSaved()).append("\n");
        sb.append("Housekeeping Savings,").append(r.totalHousekeepingSaved()).append("\n");
        sb.append("Total Utility Money Saved,").append(r.totalUtilityMoneySaved()).append("\n");
        sb.append("Est. Lease Optimization Saving,").append(r.optimizedSeatLeaseSavings()).append("\n");
        sb.append("Grand Total Money Saved,").append(r.grandTotalMoneySaved()).append("\n");
        sb.append("CO2 Saved (kg),").append(r.co2KgSaved()).append("\n");
        sb.append("Seats Auto-Released (30-min No-Show),").append(r.totalAutoCancelled()).append("\n\n");
        sb.append("Date,Attendance,Closed Floors,AC Saved,Lights Saved,Housekeeping Saved,Total Saved\n");
        for (DailySavingsPointDto p : r.dailyTrend()) {
            sb.append(p.date()).append(",")
              .append(p.attendanceCount()).append(",")
              .append(p.closedFloorsCount()).append(",")
              .append(p.acSaved()).append(",")
              .append(p.lightSaved()).append(",")
              .append(p.housekeepingSaved()).append(",")
              .append(p.totalSaved()).append("\n");
        }
        return sb.toString();
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
