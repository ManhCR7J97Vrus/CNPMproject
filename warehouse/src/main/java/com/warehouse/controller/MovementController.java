package com.warehouse.controller;

import com.warehouse.dto.request.MovementRequest;
import com.warehouse.dto.response.MovementResponse;
import com.warehouse.entity.enums.MovementType;
import com.warehouse.service.MovementService;
import jakarta.validation.Valid;
import java.util.List;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/movements")
@RequiredArgsConstructor
public class MovementController {
    private final MovementService service;

    @GetMapping
    @PreAuthorize("hasRole('MANAGER')")
    public List<MovementResponse> listMovements(@RequestParam(required = false) Long batchId,
            @RequestParam(required = false) MovementType type,
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String referenceNo) {
        return service.listMovements(batchId, type, from, to, referenceNo);
    }

    @PostMapping("/transfer")
    @PreAuthorize("hasAnyRole('STAFF', 'MANAGER')")
    public MovementResponse transferStock(@Valid @RequestBody MovementRequest.Transfer request) {
        return service.transferStock(request);
    }
}
