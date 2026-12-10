package com.warehouse.dto.response;

public record LocationResponse(
        Long id,
        String code,
        String warehouseName,
        String zoneName,
        String storageCondition,
        boolean locked,
        boolean active,
        String rackCode,
        boolean quarantine) {
}
