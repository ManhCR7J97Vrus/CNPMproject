package com.warehouse.dto.request;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;

public final class ProductRequest {
    private ProductRequest() {}

    public record Write(@NotBlank @Size(max = 30) String skuCode, @NotBlank @Size(max = 150) String name,
                        @Size(max = 100) String category, @NotBlank @Size(max = 20) String unit,
                        boolean hasExpiry, @PositiveOrZero int expiryAlertDays,
                        @NotBlank @Size(max = 30) String storageCondition, @NotNull @PositiveOrZero BigDecimal minStock,
                        boolean active, boolean perishable, @Size(max = 255) String isolationGroup,
                        List<@NotNull @Positive Long> supplierIds) {}
}
