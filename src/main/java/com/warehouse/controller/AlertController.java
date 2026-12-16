package com.warehouse.controller;

import com.warehouse.dto.response.BatchResponse;
import com.warehouse.service.BatchService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/alerts")
@RequiredArgsConstructor
public class AlertController {
    private final BatchService batches;

    @GetMapping("/low-stock")
    @PreAuthorize("hasAnyRole('STAFF', 'MANAGER')")
    public List<BatchResponse.LowStock> lowStock() {
        return batches.lowStockAlerts();
    }

    @GetMapping("/expiring")
    @PreAuthorize("hasAnyRole('STAFF', 'MANAGER')")
    public List<BatchResponse> expiring(@RequestParam(required = false) Integer withinDays) {
        return batches.expiringAlerts(withinDays);
    }
}
