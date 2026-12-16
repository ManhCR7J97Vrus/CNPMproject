package com.warehouse.dto.response;

import com.warehouse.entity.enums.BatchStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record BatchResponse(
        Long id,
        Long productId,
        Long supplierId,
        String batchNo,
        LocalDate mfgDate,
        LocalDate expiryDate,
        LocalDateTime receivedAt,
        BatchStatus status,
        String skuCode,
        String productName,
        String storageCondition) {
    public record Alerts(LocalDate asOf, java.util.List<BatchResponse> expired,
                         java.util.List<BatchResponse> expiring) {
    }

    public record LowStock(Long productId, String skuCode, String productName,
                           BigDecimal minStock, BigDecimal qtyAvailable) {
    }
}
