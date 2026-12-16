package com.warehouse.dto.response;

import java.math.BigDecimal;

public record ProductResponse(
        Long id,
        String skuCode,
        String name,
        String category,
        String unit,
        boolean hasExpiry,
        int expiryAlertDays,
        BigDecimal minStock,
        String storageCondition,
        boolean active,
        boolean perishable,
        String isolationGroup) {
    public record CatalogItem(Long id, String skuCode, String name, String unit, String storageCondition) {
    }
}
