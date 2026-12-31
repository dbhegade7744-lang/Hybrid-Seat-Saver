package com.seatsaver.dto;

import com.seatsaver.model.Booking;
import com.seatsaver.model.User;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

public class Dtos {

    // ===== Auth =====
    public record RegisterRequest(
            @NotBlank @Size(min = 2, max = 100) String name,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 6, max = 100) String password,
            String department,
            String role
    ) {}

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password
    ) {}

    public record UserDto(
            Long id,
            String name,
            String email,
            String role,
            String department,
            String employeeCode
    ) {
        public static UserDto from(User u) {
            return new UserDto(
                    u.getId(), u.getName(), u.getEmail(),
                    u.getRole().name(), u.getDepartment(), u.getEmployeeCode()
            );
        }
    }

    public record AuthResponse(String token, UserDto user) {}

    // ===== Floors & Desks =====
    public record FloorSummaryDto(
            Long id,
            Integer floorNumber,
            String name,
            String zoneCode,
            String description,
            Integer totalSeats,
            boolean isOpen,
            long bookedCount,
            long checkedInCount,
            long availableCount,
            double acCostPerDay,
            double lightCostPerDay,
            double housekeepingCostPerDay,
            double totalDailyCost,
            String decidedByName,
            String notes
    ) {}

    public record DeskAvailabilityDto(
            Long id,
            String deskNumber,
            Long floorId,
            Integer floorNumber,
            String floorName,
            Integer rowIndex,
            Integer colIndex,
            String zoneLabel,
            String amenities,
            String status, // AVAILABLE, BOOKED, CHECKED_IN, YOUR_BOOKING, FLOOR_CLOSED
            Long bookingId,
            String bookedByName,
            String bookedByDepartment,
            String startTime,
            String endTime,
            String checkInDeadline
    ) {}

    // ===== Bookings =====
    public record CreateBookingRequest(
            @NotNull Long deskId,
            @NotNull LocalDate bookingDate,
            LocalTime startTime,
            LocalTime endTime
    ) {}

    public record BookingDto(
            Long id,
            Long userId,
            String userName,
            String userEmail,
            String userDepartment,
            String employeeCode,
            Long deskId,
            String deskNumber,
            Long floorId,
            Integer floorNumber,
            String floorName,
            String zoneLabel,
            String amenities,
            LocalDate bookingDate,
            String startTime,
            String endTime,
            String status,
            LocalDateTime checkInTime,
            LocalDateTime checkInDeadline,
            LocalDateTime createdAt,
            LocalDateTime cancelledAt,
            String cancellationReason
    ) {}

    public record AutoCancelResultDto(
            int cancelledCount,
            int graceMinutes,
            LocalDateTime checkedAt,
            List<String> releasedDesks
    ) {}

    // ===== Manager =====
    public record UpdateFloorPlanRequest(
            @NotNull Long floorId,
            @NotNull LocalDate planDate,
            @NotNull Boolean isOpen,
            String notes
    ) {}

    public record DailyForecastDto(
            LocalDate date,
            String dayLabel,
            long expectedCount,
            long checkedInCount,
            long openFloors,
            long totalFloors,
            long activeSeats,
            double dailySavings
    ) {}

    public record ManagerDailySummaryDto(
            LocalDate date,
            long totalSeats,
            long comingCount,
            long bookedPendingCheckIn,
            long checkedInCount,
            long cancelledCount,
            long autoCancelledCount,
            long openFloorsCount,
            long closedFloorsCount,
            long recommendedOpenFloors,
            double projectedDailySavings,
            String recommendationText,
            int graceMinutes,
            String currencySymbol,
            List<FloorSummaryDto> floors,
            List<DailyForecastDto> forecast,
            List<BookingDto> bookings
    ) {}

    // ===== Admin Reports =====
    public record DailySavingsPointDto(
            LocalDate date,
            String label,
            long attendanceCount,
            long closedFloorsCount,
            double acSaved,
            double lightSaved,
            double housekeepingSaved,
            double totalSaved
    ) {}

    public record DepartmentUsageDto(
            String department,
            long bookingsCount,
            long checkedInCount,
            long autoCancelledCount,
            double attendanceRate
    ) {}

    public record MonthlyReportDto(
            int year,
            int month,
            String monthLabel,
            String currencySymbol,
            int totalWorkingDaysRecorded,
            long totalCapacitySeats,
            double averageDailyAttendance,
            double utilizationPercent,
            double totalBaselineUtilityCost,
            double actualUtilityCost,
            double totalAcSaved,
            double totalLightSaved,
            double totalHousekeepingSaved,
            double totalUtilityMoneySaved,
            double optimizedSeatLeaseSavings,
            double grandTotalMoneySaved,
            long totalFloorDaysClosed,
            long totalBookings,
            long totalCheckedIn,
            long totalAutoCancelled,
            long seatsRecoveredByAutoCancel,
            double co2KgSaved,
            double recommendedSeatsRightSized,
            List<DailySavingsPointDto> dailyTrend,
            List<DepartmentUsageDto> departmentBreakdown
    ) {}

    public record UpdateCostConfigRequest(
            String currencySymbol,
            Double monthlySeatLeaseCost,
            Double acCostPerFloorDay,
            Double lightCostPerFloorDay,
            Double housekeepingCostPerFloorDay,
            Integer noShowGraceMinutes,
            Integer workingDaysPerMonth,
            Double co2KgPerFloorDaySaved
    ) {}

    public record ApiError(String message, int status, LocalDateTime timestamp) {}
}
