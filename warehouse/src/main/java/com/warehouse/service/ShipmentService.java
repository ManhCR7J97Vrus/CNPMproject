package com.warehouse.service;

import com.warehouse.dto.request.ShipmentRequest;
import com.warehouse.dto.response.ShipmentResponse;
import java.security.Principal;
import java.util.List;

public interface ShipmentService {
    List<ShipmentResponse> listShipments(Principal actor);
    ShipmentResponse getShipment(Long id, Principal actor);
    ShipmentResponse create(ShipmentRequest.Create request, Principal actor);
    List<ShipmentResponse.Driver> drivers(Principal actor);
    List<ShipmentResponse.CarrierOption> carriers();
    ShipmentResponse.TrackingSuggestion suggestTracking(String carrierCode);
    ShipmentResponse markDelivered(Long id, Principal actor);
}
