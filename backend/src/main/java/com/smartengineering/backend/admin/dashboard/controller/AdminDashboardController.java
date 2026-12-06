package com.smartengineering.backend.admin.dashboard.controller;

import com.smartengineering.backend.admin.dashboard.model.AdminOverviewDTO;
import com.smartengineering.backend.admin.dashboard.service.AdminDashboardService;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/dashboard")
@org.springframework.context.annotation.Profile("!roadmap")
public class AdminDashboardController {

    private final AdminDashboardService adminDashboardService;

    public AdminDashboardController(
            AdminDashboardService adminDashboardService) {
        this.adminDashboardService = adminDashboardService;
    }

    @GetMapping("/overview")
    public AdminOverviewDTO getOverview() {
        return adminDashboardService.getOverview();
    }
}
