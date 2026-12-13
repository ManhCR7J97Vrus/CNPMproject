package com.warehouse.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;

public final class StocktakeRequest {
    private StocktakeRequest() {}

    public record Create(@NotNull @Positive Long locationId) {}

    public record Count(@NotEmpty List<@NotNull @Valid Item> items) {}

    public record Item(@NotNull @Positive Long itemId,
                       @NotNull @Min(0) @Max(Integer.MAX_VALUE) BigDecimal countedQty,
                       @Size(max = 255) String reason) {}

    public record Review(@Size(max = 255) String reason) {}
}
