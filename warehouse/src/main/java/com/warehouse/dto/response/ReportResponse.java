package com.warehouse.dto.response;

import java.math.BigDecimal;

public record ReportResponse(
        Long productId,
        String skuCode,
        BigDecimal openingQty,
        BigDecimal inboundQty,
        BigDecimal outboundQty,
        BigDecimal netAdjustment,
        BigDecimal closingQty) {
}
