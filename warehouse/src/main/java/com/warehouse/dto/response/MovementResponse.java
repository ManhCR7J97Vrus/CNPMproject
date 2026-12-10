package com.warehouse.dto.response;

import com.warehouse.entity.enums.MovementType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record MovementResponse(
        Long id,
        Long batchId,
        Long fromLocationId,
        Long toLocationId,
        MovementType movementType,
        String referenceNo,
        BigDecimal changeQty,
        LocalDateTime createdAt,
        String batchNo,
        String fromLocation,
        String toLocation,
        String createdBy,
        String approvedBy,
        String reason) {
}
