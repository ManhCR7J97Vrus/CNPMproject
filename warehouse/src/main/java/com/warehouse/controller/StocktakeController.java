package com.warehouse.controller;

import com.warehouse.dto.request.StocktakeRequest;
import com.warehouse.dto.response.StocktakeResponse;
import com.warehouse.service.impl.StocktakeServiceImpl;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/stocktakes")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('STAFF', 'MANAGER')")
public class StocktakeController {
    private final StocktakeServiceImpl service;

    @GetMapping
    public List<StocktakeResponse> list() {
        return service.list();
    }

    @GetMapping("/{id}")
    public StocktakeResponse detail(@PathVariable Long id) {
        return service.detail(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('MANAGER')")
    public StocktakeResponse create(@Valid @RequestBody StocktakeRequest.Create request) {
        return service.createStocktake(request.locationId());
    }

    @PostMapping("/{id}/count")
    public StocktakeResponse count(@PathVariable Long id, @Valid @RequestBody StocktakeRequest.Count request) {
        return service.recordCount(id, request);
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasRole('MANAGER')")
    public StocktakeResponse approve(@PathVariable Long id,
            @Valid @RequestBody(required = false) StocktakeRequest.Review request) {
        return service.approveAdjustment(id, request == null ? null : request.reason());
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasRole('MANAGER')")
    public StocktakeResponse cancel(@PathVariable Long id, @Valid @RequestBody StocktakeRequest.Review request) {
        return service.cancel(id, request.reason());
    }
}
