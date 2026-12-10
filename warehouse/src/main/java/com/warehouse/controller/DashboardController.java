package com.warehouse.controller;

import com.warehouse.dto.response.DashboardResponse;
import com.warehouse.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
public class DashboardController {
    private final ReportService reports;

    @GetMapping("/summary")
    @PreAuthorize("hasRole('MANAGER')")
    public DashboardResponse summary() {
        return reports.dashboardSummary();
    }
}
