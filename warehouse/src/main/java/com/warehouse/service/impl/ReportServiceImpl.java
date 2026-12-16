package com.warehouse.service.impl;

import com.warehouse.dto.request.ReportRequest;
import com.warehouse.dto.response.DashboardResponse;
import com.warehouse.dto.response.ReportResponse;
import com.warehouse.entity.InventoryMovement;
import com.warehouse.entity.Location;
import com.warehouse.entity.Product;
import com.warehouse.entity.enums.MovementType;
import com.warehouse.entity.enums.OutboundStatus;
import com.warehouse.repository.OutboundOrderRepository;
import com.warehouse.repository.InventoryMovementRepository;
import com.warehouse.repository.ProductRepository;
import com.warehouse.service.BatchService;
import com.warehouse.service.ReportService;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static com.warehouse.util.WarehouseRules.*;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ReportServiceImpl implements ReportService {
    private final InventoryMovementRepository movements;
    private final ProductRepository products;
    private final OutboundOrderRepository orders;
    private final BatchService batches;
    private final Clock clock;

    @Override
    public List<ReportResponse> stockSummary(ReportRequest.Period request) {
        require(!request.from().isAfter(request.to()), "from", "Ngày bắt đầu phải trước hoặc bằng ngày kết thúc");
        require(request.to().isBefore(LocalDate.of(9999, 12, 31)),
                "to", "Ngày kết thúc nằm ngoài phạm vi báo cáo");
        LocalDateTime start = request.from().atStartOfDay();
        // Lấy đến trước 0 giờ hôm sau để tính cả các giao dịch có phần lẻ giây ở cuối ngày.
        LocalDateTime endExclusive = request.to().plusDays(1).atStartOfDay();
        String warehouse = optional(request.warehouseName());
        String sku = optional(request.sku());
        Map<Long, Totals> totals = new HashMap<>();
        for (InventoryMovement movement : movements.findByCreatedAtLessThanOrderByCreatedAtAscIdAsc(endExclusive)) {
            Product product = movement.getBatch().getProduct();
            // Báo cáo cộng dồn sổ kho trong bộ nhớ nên lọc chứa chuỗi tại đây, cho kết quả như LIKE '%…%'.
            if (!containsText(sku, product.getSkuCode())) {
                continue;
            }
            boolean from = inScope(movement.getFromLocation(), warehouse);
            boolean to = inScope(movement.getToLocation(), warehouse);
            if (!from && !to) {
                continue;
            }
            // Chuyển giữa hai ô trong phạm vi báo cáo có tác động ròng bằng 0.
            // Nếu chỉ một ô thuộc phạm vi, kho nhận cộng hàng và kho gửi trừ hàng.
            BigDecimal signed = movement.getChangeQty().abs()
                    .multiply(BigDecimal.valueOf((to ? 1 : 0) - (from ? 1 : 0)));
            Totals row = totals.computeIfAbsent(product.getId(), ignored -> new Totals(product));
            if (movement.getCreatedAt().isBefore(start)) {
                // Giữ chỗ / trả giữ chỗ không làm đổi tồn thực nên không tính vào tồn đầu kỳ (giống cách tính trong kỳ).
                if (movement.getMovementType() != MovementType.RESERVE && movement.getMovementType() != MovementType.RELEASE) {
                    row.opening = row.opening.add(signed);
                }
            } else {
                row.record(movement, signed);
            }
        }
        return totals.values().stream().map(Totals::response).sorted(Comparator.comparing(ReportResponse::skuCode)).toList();
    }

    @Override
    public DashboardResponse dashboardSummary() {
        LocalDate today = LocalDate.now(clock);
        LocalDate firstDay = today.minusDays(6);
        Map<LocalDate, BigDecimal[]> byDay = new LinkedHashMap<>();
        for (int offset = 0; offset < 7; offset++) {
            byDay.put(firstDay.plusDays(offset), new BigDecimal[] {BigDecimal.ZERO, BigDecimal.ZERO});
        }
        LocalDateTime endExclusive = today.plusDays(1).atStartOfDay();
        for (InventoryMovement movement : movements.findByCreatedAtLessThanOrderByCreatedAtAscIdAsc(endExclusive)) {
            BigDecimal[] values = byDay.get(movement.getCreatedAt().toLocalDate());
            if (values == null) continue;
            if (movement.getMovementType() == MovementType.IN) {
                values[0] = values[0].add(movement.getChangeQty().abs());
            } else if (movement.getMovementType() == MovementType.OUT) {
                values[1] = values[1].add(movement.getChangeQty().abs());
            }
        }
        List<DashboardResponse.DailyMovement> chart = byDay.entrySet().stream()
                .map(entry -> new DashboardResponse.DailyMovement(entry.getKey(), entry.getValue()[0], entry.getValue()[1]))
                .toList();
        return new DashboardResponse(products.count(), batches.expiringAlerts(null).size(), batches.lowStockAlerts().size(),
                orders.findAll().stream().filter(order -> order.getStatus() == OutboundStatus.NEW).count(), chart);
    }

    private static boolean inScope(Location location, String warehouse) {
        return location != null && containsText(warehouse, location.getWarehouseName());
    }

    private static class Totals {
        private final Product product;
        private BigDecimal opening = BigDecimal.ZERO;
        private BigDecimal inbound = BigDecimal.ZERO;
        private BigDecimal outbound = BigDecimal.ZERO;
        private BigDecimal adjustment = BigDecimal.ZERO;

        Totals(Product product) {
            this.product = product;
        }

        void record(InventoryMovement movement, BigDecimal signed) {
            switch (movement.getMovementType()) {
                case IN -> inbound = inbound.add(signed);
                case OUT -> outbound = outbound.subtract(signed);
                case ADJUST, TRANSFER -> adjustment = adjustment.add(signed);
                case RESERVE, RELEASE -> { }
                default -> { }
            }
        }

        ReportResponse response() {
            return new ReportResponse(product.getId(), product.getSkuCode(), opening, inbound, outbound, adjustment,
                    opening.add(inbound).subtract(outbound).add(adjustment));
        }
    }
}
