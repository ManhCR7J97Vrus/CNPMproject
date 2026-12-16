package com.warehouse.service.impl;

import com.warehouse.dto.request.MovementRequest;
import com.warehouse.dto.response.MovementResponse;
import com.warehouse.entity.Batch;
import com.warehouse.entity.Inventory;
import com.warehouse.entity.Location;
import com.warehouse.exception.AppException;
import com.warehouse.exception.ErrorCode;
import com.warehouse.mapper.MovementMapper;
import com.warehouse.repository.BatchRepository;
import com.warehouse.repository.InventoryMovementRepository;
import com.warehouse.repository.LocationRepository;
import com.warehouse.service.MovementService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static com.warehouse.util.WarehouseRules.*;

@Service
@Transactional
@RequiredArgsConstructor
public class MovementServiceImpl implements MovementService {
    private final InventoryMovementRepository movements;
    private final BatchRepository batches;
    private final LocationRepository locations;
    private final StockLedger ledger;
    private final AccountActor actor;
    private final StockWriteLock lock;

    @Override
    @Transactional(readOnly = true)
    public List<MovementResponse> listMovements(Long batchId, com.warehouse.entity.enums.MovementType type,
                                                LocalDate from, LocalDate to, String referenceNo) {
        require(from == null || to == null || !from.isAfter(to), "from", "Ngày bắt đầu phải trước hoặc bằng ngày kết thúc");
        String reference = optional(referenceNo);
        return movements.findAllByOrderByCreatedAtAscIdAsc().stream()
                .filter(row -> batchId == null || row.getBatch().getId().equals(batchId))
                .filter(row -> type == null || row.getMovementType() == type)
                .filter(row -> reference == null || reference.equalsIgnoreCase(row.getReferenceNo()))
                .filter(row -> from == null || !row.getCreatedAt().toLocalDate().isBefore(from))
                .filter(row -> to == null || !row.getCreatedAt().toLocalDate().isAfter(to))
                .map(MovementMapper::toResponse).toList();
    }

    @Override
    public MovementResponse transferStock(MovementRequest.Transfer request) {
        lock.acquire();
        Batch batch = batches.findById(request.batchId()).orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND));
        Location from = location(request.fromLocationId());
        Location to = location(request.toLocationId());
        Inventory stock = ledger.existing(batch, from);
        BigDecimal quantity = positive(request.quantity(), "quantity");
        require(quantity.stripTrailingZeros().scale() <= 0
                        && quantity.compareTo(BigDecimal.valueOf(Integer.MAX_VALUE)) <= 0,
                "quantity", "Database hiện tại chỉ hỗ trợ số nguyên trong giới hạn INT");
        String reference = "DC-" + UUID.randomUUID().toString().replace("-", "").substring(0, 24);
        ledger.move(stock, to, quantity, false, reference, actor.require(),
                optional(request.reason()));
        return MovementMapper.toResponse(movements.findByReferenceNoIgnoreCaseOrderByCreatedAtAscIdAsc(reference).get(0));
    }

    private Location location(Long id) {
        return locations.findById(id).orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy ô kho"));
    }
}
