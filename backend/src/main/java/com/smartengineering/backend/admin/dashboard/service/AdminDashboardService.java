package com.smartengineering.backend.admin.dashboard.service;

import com.smartengineering.backend.admin.dashboard.dao.AdminDashboardDAO;
import com.smartengineering.backend.admin.dashboard.model.AdminOverviewDTO;

import org.springframework.stereotype.Service;

@Service
@org.springframework.context.annotation.Profile("!roadmap")
public class AdminDashboardService {

    private final AdminDashboardDAO adminDashboardDAO;

    public AdminDashboardService(AdminDashboardDAO adminDashboardDAO) {
        this.adminDashboardDAO = adminDashboardDAO;
    }

    public AdminOverviewDTO getOverview() {
        return adminDashboardDAO.findOverview();
    }
}
