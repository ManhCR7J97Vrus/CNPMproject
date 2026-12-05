package com.warehouse.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record DashboardResponse(long skuCount, long expiringBatchCount, long lowStockSkuCount,
                                long pendingOrderCount, List<DailyMovement> movements) {
    public record DailyMovement(LocalDate date, BigDecimal inboundQty, BigDecimal outboundQty) {
    }
}
