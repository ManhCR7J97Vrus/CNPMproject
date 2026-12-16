package com.warehouse.dto.response;

import com.warehouse.entity.enums.ShipmentStatus;

import java.time.LocalDateTime;

public record ShipmentResponse(Long id, Long outboundOrderId, String carrierName, String trackingNo,
                               ShipmentStatus status, LocalDateTime dispatchedAt, LocalDateTime deliveredAt,
                               String driverName, String driverPhone, String receiverName, String handedBy) {

    public record Driver(Long id, String username, String fullName, String phone) {
    }

    public record CarrierOption(String code, String name) {
    }

    public record TrackingSuggestion(String carrierCode, String trackingNo) {
    }
}
