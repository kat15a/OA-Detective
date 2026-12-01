package com.oadetective.controller;

import com.oadetective.dto.DashboardResponseDto;
import com.oadetective.service.WeaknessAnalyticsService;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class DashboardController {

    private final WeaknessAnalyticsService analyticsService;

    public DashboardController(WeaknessAnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of("status", "UP", "service", "oa-detective-java-backend");
    }

    @GetMapping("/dashboard")
    public DashboardResponseDto getDashboard(@RequestParam(defaultValue = "1") Long studentId) {
        return analyticsService.getDashboard(studentId);
    }
}
