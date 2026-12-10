package com.warehouse.controller;

import com.warehouse.dto.request.ReportRequest;
import com.warehouse.dto.response.ReportResponse;
import com.warehouse.service.ReportService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
public class ReportController {
    private final ReportService service;

    @GetMapping("/stock-summary")
    @PreAuthorize("hasRole('MANAGER')")
    public ResponseEntity<?> stockSummary(@Valid @ModelAttribute ReportRequest.Period request,
                                          @RequestParam(defaultValue = "json") String format) {
        List<ReportResponse> rows = service.stockSummary(request);
        if ("json".equalsIgnoreCase(format)) {
            return ResponseEntity.ok(rows);
        }
        if (!"csv".equalsIgnoreCase(format)) {
            throw new com.warehouse.exception.AppException(com.warehouse.exception.ErrorCode.VALIDATION_ERROR,
                    "format", "format phải là json hoặc csv");
        }
        StringBuilder csv = new StringBuilder("\uFEFFSKU,Opening,Inbound,Outbound,Net adjustment,Closing\r\n");
        for (ReportResponse row : rows) {
            csv.append(csvCell(row.skuCode())).append(',').append(row.openingQty().toPlainString()).append(',')
                    .append(row.inboundQty().toPlainString()).append(',').append(row.outboundQty().toPlainString()).append(',')
                    .append(row.netAdjustment().toPlainString()).append(',').append(row.closingQty().toPlainString())
                    .append("\r\n");
        }
        return ResponseEntity.ok().contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=stock-summary.csv").body(csv.toString());
    }

    private static String csvCell(String value) {
        String safe = value == null ? "" : value;
        if (!safe.isEmpty() && "=+-@".indexOf(safe.charAt(0)) >= 0) safe = "'" + safe;
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }
}
