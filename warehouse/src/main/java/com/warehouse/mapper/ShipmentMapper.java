package com.warehouse.mapper;

import com.warehouse.dto.response.ShipmentResponse;
import com.warehouse.entity.Shipment;
import com.warehouse.entity.User;

public interface ShipmentMapper {
    static ShipmentResponse toResponse(Shipment shipment, String displayedDriverName) {
        var order = shipment.getOutboundOrder();
        return new ShipmentResponse(shipment.getId(), order.getId(), shipment.getCarrierName(), shipment.getTrackingNo(),
                shipment.getStatus(), shipment.getDispatchedAt(), shipment.getDeliveredAt(), displayedDriverName,
                shipment.getDriverPhone(), shipment.getReceiverName(),
                shipment.getHandedBy() == null ? null : shipment.getHandedBy().getUsername());
    }

    static ShipmentResponse.Driver driver(User user) {
        return new ShipmentResponse.Driver(user.getId(), user.getUsername(), user.getFullName(), user.getPhone());
    }
}
