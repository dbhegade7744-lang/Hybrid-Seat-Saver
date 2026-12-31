package com.seatsaver.controller;

import com.seatsaver.dto.Dtos.*;
import com.seatsaver.model.CostConfig;
import com.seatsaver.repository.UserRepository;
import com.seatsaver.service.ConfigService;
import com.seatsaver.service.ReportService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final ReportService reportService;
    private final ConfigService configService;
    private final UserRepository userRepository;

    public AdminController(ReportService reportService,
                           ConfigService configService,
                           UserRepository userRepository) {
        this.reportService = reportService;
        this.configService = configService;
        this.userRepository = userRepository;
    }

    @GetMapping("/monthly-report")
    public MonthlyReportDto getMonthlyReport(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month
    ) {
        LocalDate now = LocalDate.now();
        int y = year != null ? year : now.getYear();
        int m = month != null ? month : now.getMonthValue();
        return reportService.generateMonthlyReport(y, m);
    }

    @GetMapping("/monthly-report/csv")
    public ResponseEntity<String> exportCsv(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month
    ) {
        LocalDate now = LocalDate.now();
        int y = year != null ? year : now.getYear();
        int m = month != null ? month : now.getMonthValue();
        String csv = reportService.exportMonthlyCsv(y, m);
        String filename = String.format("SeatSaver_Report_%d_%02d.csv", y, m);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + filename)
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }

    @GetMapping("/cost-config")
    public CostConfig getCostConfig() {
        return configService.getConfig();
    }

    @PutMapping("/cost-config")
    public CostConfig updateCostConfig(@RequestBody UpdateCostConfigRequest request) {
        return configService.updateConfig(request);
    }

    @GetMapping("/users")
    public List<UserDto> listUsers() {
        return userRepository.findAll().stream().map(UserDto::from).toList();
    }
}
