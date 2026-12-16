package com.warehouse.service;

import com.warehouse.dto.request.MovementRequest;
import com.warehouse.dto.response.MovementResponse;
import com.warehouse.entity.enums.MovementType;
import java.time.LocalDate;
import java.util.List;

public interface MovementService {
    List<MovementResponse> listMovements(Long batchId, MovementType type, LocalDate from, LocalDate to, String referenceNo);

    MovementResponse transferStock(MovementRequest.Transfer request);
}
