package com.warehouse.service.impl;

import static com.warehouse.entity.enums.StocktakeStatus.*;
import static com.warehouse.util.WarehouseRules.*;

import com.warehouse.dto.request.StocktakeRequest;
import com.warehouse.dto.response.StocktakeResponse;
import com.warehouse.entity.*;
import com.warehouse.entity.enums.Role;
import com.warehouse.entity.enums.StocktakeStatus;
import com.warehouse.exception.AppException;
import com.warehouse.exception.ErrorCode;
import com.warehouse.repository.InventoryMovementRepository;
import com.warehouse.repository.InventoryRepository;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.warehouse.repository.StocktakeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(isolation = Isolation.READ_COMMITTED)
public class StocktakeServiceImpl {
    private final StocktakeRepository sheets;
    private final InventoryRepository inventory;
    private final InventoryMovementRepository movements;
    private final StocktakeGuard guard;
    private final StockWriteLock lock;
    private final StockLedger ledger;
    private final AccountActor actor;

    @Transactional(readOnly = true)
    public List<StocktakeResponse> list() {
        guard.requireInstalled();
        return sheets.findAllByOrderByIdDesc().stream().map(StocktakeResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public StocktakeResponse detail(Long id) {
        guard.requireInstalled();
        return StocktakeResponse.from(sheets.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND)));
    }

    private User manager() {
        User user = actor.require();
        if (user.getRole() != Role.MANAGER) {
            throw new AppException(ErrorCode.FORBIDDEN);
        }
        return user;
    }

    public StocktakeResponse createStocktake(Long locationId) {
        User user = manager();
        guard.requireInstalled();
        lock.acquire();
        Location location = guard.lockFreeLocation(locationId);
        if (location.isLocked()) {
            throw new AppException(ErrorCode.LOCATION_LOCKED);
        }
        state(location.isActive(), "Ô đã ngừng hoạt động");
        List<Inventory> rows = inventory.findByLocationIdOrderById(locationId);
        state(!rows.isEmpty(), "Ô chưa có dòng tồn");

        Stocktake sheet = new Stocktake();
        sheet.setLocation(location);
        sheet.setCreatedBy(user);
        sheet.setStatus(COUNTING);
        sheet.setReferenceNo(nextReference());
        sheet.setSnapshotAt(ledger.now());
        rows.forEach(sheet::snapshot);
        return StocktakeResponse.from(sheets.saveAndFlush(sheet));
    }

    private String nextReference() {
        String reference;
        do {
            reference = documentNo("KK");
        } while (sheets.existsByReferenceNo(reference)
                || !movements.findByReferenceNoIgnoreCaseOrderByCreatedAtAscIdAsc(reference).isEmpty());
        return reference;
    }

    private Stocktake lockedSheet(Long id) {
        guard.requireInstalled();
        lock.acquire();
        return sheets.findLockedById(id).orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND));
    }

    public StocktakeResponse recordCount(Long id, StocktakeRequest.Count request) {
        User counter = actor.require();
        if (counter.getRole() != Role.STAFF && counter.getRole() != Role.MANAGER) {
            throw new AppException(ErrorCode.FORBIDDEN);
        }
        Stocktake sheet = lockedSheet(id);
        state(sheet.getStatus() == COUNTING, "Phiếu không còn nhận số đếm");
        Map<Long, StocktakeRequest.Item> items = new HashMap<>();
        for (var item : request.items()) {
            require(items.putIfAbsent(item.itemId(), item) == null, "items", "Trùng dòng kiểm kê");
        }
        require(items.size() == sheet.getLines().size(), "items", "Cần gửi đủ các dòng");
        for (StocktakeLine line : sheet.getLines()) {
            var item = items.get(line.getId());
            require(item != null, "items", "Dòng không thuộc phiếu");
            BigDecimal qty = item.countedQty();
            require(qty != null && qty.signum() >= 0 && qty.stripTrailingZeros().scale() <= 0
                    && qty.compareTo(BigDecimal.valueOf(Integer.MAX_VALUE)) <= 0,
                    "countedQty", "Số đếm phải là số nguyên từ 0 đến 2147483647");
            state(qty.intValueExact() >= line.getReservedQty(), "Số đếm thấp hơn lượng đang giữ");
            if (qty.intValueExact() != line.getExpectedQty()) {
                text(item.reason(), "reason");
            }
        }
        for (StocktakeLine line : sheet.getLines()) {
            var item = items.get(line.getId());
            line.setCountedQty(item.countedQty().intValueExact());
            line.setReason(optional(item.reason()));
        }
        sheet.setCountedBy(counter);
        sheet.setCountedAt(ledger.now());
        sheet.setStatus(SUBMITTED);
        return StocktakeResponse.from(sheet);
    }

    public StocktakeResponse approveAdjustment(Long id, String reason) {
        User reviewer = manager();
        Stocktake sheet = lockedSheet(id);
        state(sheet.getStatus() == SUBMITTED, "Phiếu chưa chờ duyệt hoặc đã xử lý");
        Map<Long, Inventory> balances = checkedBalances(sheet);
        for (StocktakeLine line : sheet.getLines()) {
            if (line.getCountedQty() != line.getExpectedQty()) {
                ledger.adjust(balances.get(line.getBatch().getId()), BigDecimal.valueOf(line.getCountedQty()),
                        sheet.getReferenceNo(), reviewer, line.getReason());
            }
        }
        return finish(sheet, APPROVED, reviewer, optional(reason));
    }

    private Map<Long, Inventory> checkedBalances(Stocktake sheet) {
        Long locationId = sheet.getLocation().getId();
        Map<Long, Inventory> balances = new HashMap<>();
        for (Inventory row : inventory.findByLocationIdOrderById(locationId)) {
            balances.put(row.getBatch().getId(), row);
        }
        state(!balances.isEmpty() && balances.size() == sheet.getLines().size(), "Danh sách lô đã thay đổi");
        // Hai danh sách có cùng số lượng lô vẫn có thể khác nhau về mã lô.
        for (StocktakeLine line : sheet.getLines()) {
            Inventory row = balances.get(line.getBatch().getId());
            // Tồn thực khớp chưa đủ để xác nhận lượng giữ chỗ vẫn đúng như lúc mở phiếu.
            state(row != null && row.getQtyOnHand().intValueExact() == line.getExpectedQty()
                    && row.getQtyReserved().intValueExact() == line.getReservedQty(),
                    "Tồn hoặc lượng giữ đã thay đổi, cần kiểm lại");
            state(line.getCountedQty() != null && line.getCountedQty() >= line.getReservedQty(),
                    "Số đếm thiếu hoặc thấp hơn lượng giữ");
            if (line.getCountedQty() != line.getExpectedQty()) {
                text(line.getReason(), "reason");
            }
        }
        return balances;
    }

    public StocktakeResponse cancel(Long id, String reason) {
        User reviewer = manager();
        Stocktake sheet = lockedSheet(id);
        state(sheet.getStatus() == COUNTING || sheet.getStatus() == SUBMITTED, "Phiếu đã xử lý");
        return finish(sheet, CANCELLED, reviewer, text(reason, "reason"));
    }

    private StocktakeResponse finish(Stocktake sheet, StocktakeStatus status, User reviewer, String reason) {
        sheet.setReviewedBy(reviewer);
        sheet.setReviewedAt(ledger.now());
        sheet.setReviewReason(reason);
        sheet.setStatus(status);
        return StocktakeResponse.from(sheet);
    }
}
