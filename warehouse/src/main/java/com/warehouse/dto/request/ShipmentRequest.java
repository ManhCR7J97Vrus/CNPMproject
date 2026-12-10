package com.warehouse.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public final class ShipmentRequest {
    private ShipmentRequest() {}

    public record Create(@NotNull @Positive Long outboundOrderId, @NotBlank @Size(max = 100) String carrierName,
                         @NotNull @Positive Long driverUserId, @Size(max = 50) String trackingNo) {}
}
