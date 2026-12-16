package com.warehouse.service;

import com.warehouse.dto.request.ReportRequest;
import com.warehouse.dto.response.ReportResponse;
import com.warehouse.dto.response.DashboardResponse;
import java.util.List;

public interface ReportService {
    List<ReportResponse> stockSummary(ReportRequest.Period request);
    DashboardResponse dashboardSummary();
}
