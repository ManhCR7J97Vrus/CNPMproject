package com.warehouse.service.impl;

import com.warehouse.dto.response.OutboundOrderResponse;
import com.warehouse.entity.*;
import com.warehouse.mapper.OutboundOrderMapper;
import com.warehouse.repository.InventoryRepository;
import java.math.BigDecimal;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class PickingPlanner {
    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private final InventoryRepository inventory;
    private final StockLedger ledger;
    private final StorageRules storage;

    record Reservation(Long itemId, Inventory row, BigDecimal quantity) {}

    record Plan(List<Reservation> reservations, List<OutboundOrderResponse.Shortage> shortages) {
        OutboundOrderResponse.Plan response() {
            var allocations = reservations.stream()
                    .map(r -> OutboundOrderMapper.allocation(r.itemId(), r.row(), r.quantity(), ZERO)).toList();
            return new OutboundOrderResponse.Plan(allocations, shortages);
        }
    }

    Plan plan(List<OutboundItem> demands) {
        return plan(demands, false);
    }

    Plan planForUpdate(List<OutboundItem> demands) {
        return plan(demands, true);
    }

    private Plan plan(List<OutboundItem> demands, boolean lockRows) {
        Map<Long, BigDecimal> allocated = new HashMap<>();
        Map<Long, List<Inventory>> choices = new HashMap<>();
        List<Reservation> reservations = new ArrayList<>();
        List<OutboundOrderResponse.Shortage> shortages = new ArrayList<>();
        Map<Long, Product> products = new HashMap<>();
        demands.forEach(demand -> products.putIfAbsent(demand.getProduct().getId(), demand.getProduct()));
        products.values().stream().sorted(Comparator.comparing(Product::getId)).forEach(product ->
                choices.put(product.getId(), candidates(product, lockRows)));
        for (OutboundItem demand : demands) {
            Product product = demand.getProduct();
            List<Inventory> candidates = choices.get(product.getId());
            BigDecimal remaining = demand.getQtyRequested();
            for (Inventory row : candidates) {
                if (remaining.signum() == 0) {
                    break;
                }
                String required = demand.getStorageCondition();
                if (required != null && (!required.equals(storage.condition(row.getBatch()))
                        || !required.equals(row.getLocation().getStorageCondition()))) {
                    continue;
                }
                // Trừ cả phần đã phân bổ cho các dòng trước để tránh tính cùng một lượng hàng hai lần.
                BigDecimal available = ledger.available(row).subtract(allocated.getOrDefault(row.getId(), ZERO));
                if (available.signum() <= 0) {
                    continue;
                }
                BigDecimal quantity = remaining.min(available);
                reservations.add(new Reservation(demand.getId(), row, quantity));
                allocated.merge(row.getId(), quantity, BigDecimal::add);
                remaining = remaining.subtract(quantity);
            }
            if (remaining.signum() > 0) {
                shortages.add(new OutboundOrderResponse.Shortage(product.getId(), product.getSkuCode(), remaining));
            }
        }
        return new Plan(reservations, shortages);
    }

    private List<Inventory> candidates(Product product, boolean lockRows) {
        Comparator<Inventory> received = Comparator
                .comparing((Inventory row) -> row.getBatch().getReceivedAt(), Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(row -> row.getBatch().getBatchNo())
                .thenComparing(row -> row.getLocation().getCode())
                .thenComparing(Inventory::getId);
        // Nếu hai lô cùng hạn sử dụng, ưu tiên lô nhập trước.
        Comparator<Inventory> sorted = product.isHasExpiry()
                ? Comparator.comparing((Inventory row) -> row.getBatch().getExpiryDate(),
                      Comparator.nullsLast(Comparator.naturalOrder())).thenComparing(received)
                : received;
        List<Inventory> rows = lockRows
                ? inventory.findByBatchProductIdAndQtyOnHandGreaterThanForUpdate(product.getId(), ZERO)
                : inventory.findByBatchProductIdAndQtyOnHandGreaterThan(product.getId(), ZERO);
        return rows.stream()
                .filter(row -> ledger.available(row).signum() > 0).sorted(sorted).toList();
    }
}
