package com.warehouse.controller;

import com.warehouse.dto.request.ShipmentRequest;
import com.warehouse.dto.response.ShipmentResponse;
import com.warehouse.service.ShipmentService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/shipments")
@RequiredArgsConstructor
public class ShipmentController {
    private final ShipmentService service;

    @GetMapping
    @PreAuthorize("hasAnyRole('STAFF', 'MANAGER')")
    public List<ShipmentResponse> list(Principal actor) {
        return service.listShipments(actor);
    }

    @GetMapping("/mine")
    @PreAuthorize("hasRole('DRIVER')")
    public List<ShipmentResponse> myShipments(Principal actor) {
        return service.listShipments(actor);
    }

    @GetMapping("/drivers")
    @PreAuthorize("hasRole('MANAGER')")
    public List<ShipmentResponse.Driver> drivers(Principal actor) {
        return service.drivers(actor);
    }

    @GetMapping("/carriers")
    @PreAuthorize("hasAnyRole('STAFF', 'MANAGER')")
    public List<ShipmentResponse.CarrierOption> carriers() {
        return service.carriers();
    }

    @GetMapping("/tracking-suggestion")
    @PreAuthorize("hasRole('MANAGER')")
    public ShipmentResponse.TrackingSuggestion suggestTracking(@RequestParam String carrier) {
        return service.suggestTracking(carrier);
    }

    @PostMapping("/{id}/delivered")
    @PreAuthorize("hasAnyRole('DRIVER', 'STAFF', 'MANAGER')")
    public ShipmentResponse markDelivered(@PathVariable Long id, Principal actor) {
        return service.markDelivered(id, actor);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('DRIVER', 'STAFF', 'MANAGER')")
    public ShipmentResponse getShipment(@PathVariable Long id, Principal actor) {
        return service.getShipment(id, actor);
    }

    @PostMapping
    @PreAuthorize("hasRole('MANAGER')")
    public ShipmentResponse create(@Valid @RequestBody ShipmentRequest.Create request, Principal actor) {
        return service.create(request, actor);
    }
}
