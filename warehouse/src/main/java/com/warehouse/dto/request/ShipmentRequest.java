package com.warehouse.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public final class ShipmentRequest {
    private ShipmentRequest() {}

    /**
     * carrierCode là mã trong {@link com.warehouse.entity.enums.Carrier}. Tài xế không bắt buộc.
     * Bỏ trống trackingNo thì hệ thống tự sinh theo quy tắc {MÃ ĐVVC}-{yyMMdd}-{STT 4 chữ số}.
     */
    public record Create(@NotNull @Positive Long outboundOrderId, @NotBlank @Size(max = 20) String carrierCode,
                         @Positive Long driverUserId, @Size(max = 50) String trackingNo) {}
}
