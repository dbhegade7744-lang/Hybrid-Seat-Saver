package com.seatsaver.config;

import com.seatsaver.model.*;
import com.seatsaver.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    @Value("${seatsaver.seed-data:true}")
    private boolean seedData;

    private final UserRepository userRepository;
    private final FloorRepository floorRepository;
    private final DeskRepository deskRepository;
    private final BookingRepository bookingRepository;
    private final FloorPlanRepository floorPlanRepository;
    private final CostConfigRepository costConfigRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository,
                           FloorRepository floorRepository,
                           DeskRepository deskRepository,
                           BookingRepository bookingRepository,
                           FloorPlanRepository floorPlanRepository,
                           CostConfigRepository costConfigRepository,
                           PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.floorRepository = floorRepository;
        this.deskRepository = deskRepository;
        this.bookingRepository = bookingRepository;
        this.floorPlanRepository = floorPlanRepository;
        this.costConfigRepository = costConfigRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!seedData || floorRepository.count() > 0) {
            return;
        }
        log.info("Seeding SeatSaver demo data (100 desks across 4 floors, hybrid attendance history)...");

        // 1. Default Cost Config (INR)
        CostConfig cfg = new CostConfig();
        cfg.setCurrencySymbol("₹");
        cfg.setMonthlySeatLeaseCost(4500.0);
        cfg.setAcCostPerFloorDay(1800.0);
        cfg.setLightCostPerFloorDay(650.0);
        cfg.setHousekeepingCostPerFloorDay(450.0);
        cfg.setNoShowGraceMinutes(30);
        cfg.setWorkingDaysPerMonth(22);
        cfg.setCo2KgPerFloorDaySaved(18.5);
        costConfigRepository.save(cfg);

        // 2. Four Floors x 25 Desks = 100 Seats
        List<Floor> floors = List.of(
                new Floor(1, "Floor 1 · Atrium East", "F1", "Main entry floor with quiet pods & fast Wi-Fi", 25, 1800.0, 650.0, 450.0),
                new Floor(2, "Floor 2 · Studio North", "F2", "Dual-monitor engineering & design wing", 25, 1800.0, 650.0, 450.0),
                new Floor(3, "Floor 3 · Collaboration Hub", "F3", "Project squads & huddle tables near pantry", 25, 1800.0, 650.0, 450.0),
                new Floor(4, "Floor 4 · Skyline Terrace", "F4", "Flex expansion floor — closed on lean days", 25, 1800.0, 650.0, 450.0)
        );
        floors = floorRepository.saveAll(floors);

        String[] zoneLabels = {"Window Row", "Focus Bay", "Center Pod", "Team Row", "Quiet Corner"};
        String[] amenityPool = {
                "Dual Monitor · Ergonomic Chair",
                "USB-C Dock · Power Strip",
                "Single Monitor · Window Light",
                "Standing Desk · Acoustic Panel",
                "Docking Station · Whiteboard"
        };

        List<Desk> allDesks = new ArrayList<>();
        for (Floor f : floors) {
            for (int r = 0; r < 5; r++) {
                char rowChar = (char) ('A' + r);
                for (int c = 0; c < 5; c++) {
                    String num = String.format("%s-%c%02d", f.getZoneCode(), rowChar, c + 1);
                    String zone = zoneLabels[r];
                    String amenities = amenityPool[(r + c) % amenityPool.length];
                    allDesks.add(new Desk(num, f, r, c, zone, amenities));
                }
            }
        }
        allDesks = deskRepository.saveAll(allDesks);

        // 3. Users (3 primary demo accounts + realistic pool of employees across departments)
        String demoPass = passwordEncoder.encode("password123");
        User employee = new User("Aarav Sharma", "employee@seatsaver.in", demoPass, User.Role.EMPLOYEE, "Engineering", "EMP-001");
        User manager = new User("Priya Nair", "manager@seatsaver.in", demoPass, User.Role.MANAGER, "Operations", "MGR-001");
        User admin = new User("Rohan Verma", "admin@seatsaver.in", demoPass, User.Role.ADMIN, "Finance & Admin", "ADM-001");

        List<User> users = new ArrayList<>(List.of(employee, manager, admin));
        String[][] roster = {
                {"Ananya Iyer", "Engineering"}, {"Kabir Patel", "Product"}, {"Diya Reddy", "Design"},
                {"Vikram Singh", "Engineering"}, {"Meera Joshi", "Marketing"}, {"Arjun Rao", "Data Science"},
                {"Neha Gupta", "HR"}, {"Siddharth Das", "Engineering"}, {"Ishita Kapoor", "Sales"},
                {"Karthik Menon", "Engineering"}, {"Riya Sen", "Design"}, {"Dev Malhotra", "Product"},
                {"Pooja Krishnan", "Finance & Admin"}, {"Nikhil Bhat", "Data Science"}, {"Tanvi Kulkarni", "Engineering"},
                {"Rahul Verma", "Sales"}, {"Shruti Jain", "Marketing"}, {"Aditya Bose", "Engineering"},
                {"Kavya Pillai", "Product"}, {"Pranav Desai", "Engineering"}, {"Sneha Tiwari", "HR"},
                {"Varun Khanna", "Data Science"}, {"Nandini Rao", "Design"}, {"Harsh Agarwal", "Engineering"},
                {"Simran Kaur", "Operations"}, {"Yash Mehta", "Engineering"}, {"Aisha Khan", "Product"},
                {"Manish Yadav", "Sales"}, {"Bhavna Saxena", "Marketing"}, {"Ritesh Sinha", "Engineering"},
                {"Tanya Chopra", "Design"}, {"Gaurav Dubey", "Engineering"}, {"Priti Mishra", "Finance & Admin"},
                {"Saurabh Kulkarni", "Data Science"}, {"Mitali Shah", "HR"}, {"Kunal Sethi", "Engineering"},
                {"Swati Pandey", "Product"}, {"Akash Tiwari", "Engineering"}, {"Divya Menon", "Sales"},
                {"Rajesh Nair", "Operations"}, {"Zoya Mirza", "Design"}, {"Omkar Patil", "Engineering"},
                {"Nisha Arora", "Marketing"}, {"Deepak Joshi", "Data Science"}, {"Shreya Ghosh", "Engineering"},
                {"Vivek Iyer", "Product"}, {"Komal Bajaj", "Engineering"}, {"Tarun Gill", "Sales"},
                {"Isha Thakur", "Design"}, {"Sandeep Rao", "Engineering"}, {"Pallavi Deshmukh", "HR"},
                {"Mohit Bansal", "Engineering"}, {"Richa Verma", "Marketing"}, {"Sameer Kulkarni", "Data Science"},
                {"Payal Sharma", "Product"}, {"Ankit Choudhary", "Engineering"}, {"Rekha Iyer", "Operations"},
                {"Nitin Kapoor", "Sales"}, {"Farah Ali", "Design"}, {"Kiran Reddy", "Engineering"}
        };

        int idx = 2;
        for (String[] entry : roster) {
            String email = entry[0].toLowerCase().replace(" ", ".") + "@seatsaver.in";
            String code = String.format("EMP-%03d", idx++);
            users.add(new User(entry[0], email, demoPass, User.Role.EMPLOYEE, entry[1], code));
        }
        users = userRepository.saveAll(users);

        // 4. Historical weekday attendance & floor plans for the current month (up to yesterday)
        LocalDate today = LocalDate.now();
        LocalDate monthStart = today.withDayOfMonth(1);
        Random rng = new Random(42);
        List<Booking> historicalBookings = new ArrayList<>();
        List<FloorPlan> floorPlans = new ArrayList<>();

        LocalDate cursor = monthStart;
        while (cursor.isBefore(today)) {
            DayOfWeek dow = cursor.getDayOfWeek();
            if (dow != DayOfWeek.SATURDAY && dow != DayOfWeek.SUNDAY) {
                // Realistic hybrid pattern: Tue/Wed/Thu are busier (55-68), Mon/Fri are lean (38-49)
                int coming;
                if (dow == DayOfWeek.TUESDAY || dow == DayOfWeek.WEDNESDAY || dow == DayOfWeek.THURSDAY) {
                    coming = 54 + rng.nextInt(15); // 54-68 employees
                } else {
                    coming = 36 + rng.nextInt(14); // 36-49 employees
                }

                // Open only the floors actually needed (smart floor consolidation)
                int floorsNeeded = (int) Math.ceil((double) coming / 25.0);
                floorsNeeded = Math.max(2, Math.min(4, floorsNeeded));

                for (int i = 0; i < floors.size(); i++) {
                    boolean open = i < floorsNeeded;
                    String note = open
                            ? "Active zone — AC & lights scheduled"
                            : "Consolidated to save AC, lights & housekeeping";
                    floorPlans.add(new FloorPlan(floors.get(i), cursor, open, manager.getName(), note));
                }

                int openDeskCount = Math.min(coming, floorsNeeded * 25);
                List<User> pool = new ArrayList<>(users.subList(3, users.size()));
                Collections.shuffle(pool, rng);

                for (int s = 0; s < openDeskCount && s < pool.size(); s++) {
                    Desk desk = allDesks.get(s);
                    User u = pool.get(s);
                    Booking b = new Booking(u, desk, cursor, LocalTime.of(9, 30), LocalTime.of(18, 30));
                    // ~8% no-shows auto-cancelled after 30 mins
                    if (rng.nextDouble() < 0.08) {
                        b.setStatus(Booking.Status.AUTO_CANCELLED);
                        b.setCancelledAt(LocalDateTime.of(cursor, LocalTime.of(10, 0)));
                        b.setCancellationReason("Auto-cancelled: employee did not check in within 30 mins.");
                    } else {
                        b.setStatus(Booking.Status.COMPLETED);
                        b.setCheckInTime(LocalDateTime.of(cursor, LocalTime.of(9, 30 + rng.nextInt(25))));
                    }
                    historicalBookings.add(b);
                }
            }
            cursor = cursor.plusDays(1);
        }

        // 5. Today's live floor plan: lean day with 50 seats open (F1, F2) + F3 open, F4 CLOSED to show instant AC/light saving!
        floorPlans.add(new FloorPlan(floors.get(0), today, true, manager.getName(), "Core floor — AC & lights ON"));
        floorPlans.add(new FloorPlan(floors.get(1), today, true, manager.getName(), "Engineering & Design — AC & lights ON"));
        floorPlans.add(new FloorPlan(floors.get(2), today, true, manager.getName(), "Overflow collaboration zone"));
        floorPlans.add(new FloorPlan(floors.get(3), today, false, manager.getName(), "Lean day consolidation — AC & lights OFF"));

        // Seed realistic bookings for today across Floors 1-3 (leaving plenty of open seats for employee demo!)
        List<User> todayPool = new ArrayList<>(users.subList(3, users.size()));
        Collections.shuffle(todayPool, rng);
        int[] todaySeatIndices = {
                0, 1, 2, 4, 5, 6, 8, 9, 10, 12, 13, 15, 16, 18, 20, 21, 22,       // 17 on F1
                25, 26, 27, 29, 30, 32, 33, 34, 36, 37, 39, 41, 42, 44, 46,        // 15 on F2
                50, 51, 53, 55, 57, 60, 62, 65, 68, 70                              // 10 on F3 = 42 total today
        };
        LocalTime nowTime = LocalTime.now().withSecond(0).withNano(0);
        LocalTime safeStart = nowTime.isBefore(LocalTime.of(22, 0)) ? nowTime.minusMinutes(10) : LocalTime.of(9, 30);
        if (safeStart.isBefore(LocalTime.of(0, 30))) safeStart = LocalTime.of(0, 30);
        for (int i = 0; i < todaySeatIndices.length && i < todayPool.size(); i++) {
            Desk desk = allDesks.get(todaySeatIndices[i]);
            User u = todayPool.get(i);
            Booking b = new Booking(u, desk, today, safeStart, LocalTime.of(23, 59));
            if (i < 29) {
                b.setStatus(Booking.Status.CHECKED_IN);
                b.setCheckInTime(LocalDateTime.of(today, safeStart.plusMinutes(5)));
            } else if (i == todaySeatIndices.length - 1) {
                // One sample already auto-cancelled today so the UI immediately highlights the 30-min rule
                b.setStatus(Booking.Status.AUTO_CANCELLED);
                b.setStartTime(LocalTime.of(9, 0));
                b.setCancelledAt(LocalDateTime.now().minusMinutes(18));
                b.setCancellationReason("Auto-cancelled: employee did not check in within 30 mins.");
            } else {
                // Keep within active 30-min window so they appear as "Pending check-in"
                b.setStatus(Booking.Status.BOOKED);
            }
            historicalBookings.add(b);
        }

        // Future 5 days pre-booked snapshot so the Manager 7-day forecast chart looks rich
        for (int dayOffset = 1; dayOffset <= 6; dayOffset++) {
            LocalDate fd = today.plusDays(dayOffset);
            if (fd.getDayOfWeek() == DayOfWeek.SATURDAY || fd.getDayOfWeek() == DayOfWeek.SUNDAY) continue;
            int planned = (fd.getDayOfWeek() == DayOfWeek.TUESDAY || fd.getDayOfWeek() == DayOfWeek.WEDNESDAY || fd.getDayOfWeek() == DayOfWeek.THURSDAY)
                    ? 56 + rng.nextInt(10)
                    : 38 + rng.nextInt(8);
            int needed = Math.max(2, Math.min(4, (int) Math.ceil((double) planned / 25.0)));
            for (int i = 0; i < floors.size(); i++) {
                floorPlans.add(new FloorPlan(floors.get(i), fd, i < needed, manager.getName(),
                        i < needed ? "Scheduled open" : "Scheduled OFF to save AC & lights"));
            }
            Collections.shuffle(todayPool, rng);
            for (int s = 0; s < Math.min(planned, todayPool.size()) && s < needed * 25; s++) {
                Booking b = new Booking(todayPool.get(s), allDesks.get(s), fd, LocalTime.of(9, 30), LocalTime.of(18, 30));
                b.setStatus(Booking.Status.BOOKED);
                historicalBookings.add(b);
            }
        }

        floorPlanRepository.saveAll(floorPlans);
        bookingRepository.saveAll(historicalBookings);

        log.info("SeatSaver seed complete: {} floors, {} desks, {} users, {} bookings",
                floors.size(), allDesks.size(), users.size(), historicalBookings.size());
    }
}
