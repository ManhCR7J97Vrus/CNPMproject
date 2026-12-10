package com.warehouse.inventory;

import static com.warehouse.support.TestData.assertAppError;
import static com.warehouse.support.TestData.batch;
import static com.warehouse.support.TestData.location;
import static com.warehouse.support.TestData.milk;
import static com.warehouse.support.TestData.noodles;
import static com.warehouse.support.TestData.qty;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.warehouse.dto.request.ReportRequest;
import com.warehouse.dto.response.ReportResponse;
import com.warehouse.entity.Batch;
import com.warehouse.entity.InventoryMovement;
import com.warehouse.entity.Location;
import com.warehouse.entity.enums.BatchStatus;
import com.warehouse.entity.enums.MovementType;
import com.warehouse.exception.ErrorCode;
import com.warehouse.service.impl.ReportServiceImpl;
import com.warehouse.service.impl.ServiceFixtures;
import com.warehouse.service.impl.ServiceFixtures.Repos;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Module 8 - Báo cáo nhập - xuất - tồn (ReportServiceImpl)")
class ReportServiceTest {
    static final LocalDate NOV_1 = LocalDate.of(2026, 11, 1);
    static final LocalDate NOV_30 = LocalDate.of(2026, 11, 30);

    final Repos repos = new Repos();
    final List<InventoryMovement> ledger = new ArrayList<>();
    ReportServiceImpl service;
    Batch mi;
    Location a0101;
    Location a0103;
    Location a0301;

    @BeforeEach
    void setUp() {
        mi = batch(1, noodles(), "MI2509-A", LocalDate.of(2027, 4, 30), BatchStatus.OK);
        a0101 = location(1, "A-01-01", "AMBIENT");
        a0103 = location(3, "A-01-03", "AMBIENT");
        a0301 = location(13, "A-03-01", "AMBIENT");
        when(repos.movements.findByCreatedAtLessThanOrderByCreatedAtAscIdAsc(any())).thenAnswer(call -> {
            LocalDateTime end = call.getArgument(0);
            return ledger.stream().filter(m -> m.getCreatedAt().isBefore(end)).toList();
        });
        service = ServiceFixtures.reportService(repos);
    }

    /** Thêm một dòng sổ biến động (giống cách StockLedger ghi: from = ô bị trừ, to = ô được cộng). */
    private void move(Batch batch, MovementType type, int quantity, Location from, Location to, LocalDateTime at) {
        InventoryMovement movement = mock(InventoryMovement.class);
        when(movement.getBatch()).thenReturn(batch);
        when(movement.getMovementType()).thenReturn(type);
        when(movement.getChangeQty()).thenReturn(qty(quantity));
        when(movement.getFromLocation()).thenReturn(from);
        when(movement.getToLocation()).thenReturn(to);
        when(movement.getCreatedAt()).thenReturn(at);
        ledger.add(movement);
    }

    private void history() {
        move(mi, MovementType.IN, 600, null, a0101, LocalDateTime.of(2026, 9, 10, 10, 0));
        move(mi, MovementType.OUT, -100, a0101, null, LocalDateTime.of(2026, 10, 15, 10, 0));
        move(mi, MovementType.IN, 100, null, a0103, LocalDateTime.of(2026, 11, 5, 9, 0));
        move(mi, MovementType.OUT, -50, a0101, null, LocalDateTime.of(2026, 11, 10, 15, 0));
        move(mi, MovementType.TRANSFER, 100, a0101, a0301, LocalDateTime.of(2026, 11, 12, 8, 0));
        move(mi, MovementType.RESERVE, 30, a0101, null, LocalDateTime.of(2026, 11, 20, 9, 0));
    }

    private ReportResponse only(List<ReportResponse> rows) {
        assertThat(rows).hasSize(1);
        return rows.get(0);
    }

    @Test
    @DisplayName("Từ ngày sau đến ngày thì báo lỗi")
    void fromAfterTo() {
        assertAppError(() -> service.stockSummary(new ReportRequest.Period(NOV_30, NOV_1, null, null)),
                ErrorCode.VALIDATION_ERROR, "Ngày bắt đầu phải trước hoặc bằng ngày kết thúc");
    }

    @Test
    @DisplayName("Tháng 11: tồn đầu 500, nhập 100, xuất 50, chuyển ô cùng kho không làm đổi tồn, tồn cuối 550")
    void monthlySummary() {
        history();

        ReportResponse row = only(service.stockSummary(new ReportRequest.Period(NOV_1, NOV_30, null, null)));

        assertThat(row.skuCode()).isEqualTo("MI-HH-001");
        assertThat(row.openingQty()).isEqualByComparingTo("500");
        assertThat(row.inboundQty()).isEqualByComparingTo("100");
        assertThat(row.outboundQty()).isEqualByComparingTo("50");
        assertThat(row.netAdjustment()).isEqualByComparingTo("0");
        assertThat(row.closingQty()).isEqualByComparingTo("550");
    }

    @Test
    @DisplayName("Giữ chỗ trước kỳ không làm giảm tồn đầu kỳ (lỗi tồn đầu tháng 12 đã sửa)")
    void reservationsDoNotChangeOpeningStock() {
        history();

        ReportResponse row = only(service.stockSummary(
                new ReportRequest.Period(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 5), null, null)));

        assertThat(row.openingQty()).isEqualByComparingTo("550");
        assertThat(row.closingQty()).isEqualByComparingTo("550");
    }

    @Test
    @DisplayName("Lọc theo SKU chỉ trả dòng của SKU đó")
    void filterBySku() {
        history();
        Batch sua = batch(4, milk(), "SUA2611-B", LocalDate.of(2026, 12, 20), BatchStatus.OK);
        move(sua, MovementType.IN, 400, null, location(8, "B-01-02", "COLD"), LocalDateTime.of(2026, 11, 8, 9, 0));

        assertThat(service.stockSummary(new ReportRequest.Period(NOV_1, NOV_30, null, "sua-vm-001")))
                .extracting(ReportResponse::skuCode).containsExactly("SUA-VM-001");
        assertThat(service.stockSummary(new ReportRequest.Period(NOV_1, NOV_30, null, null)))
                .extracting(ReportResponse::skuCode).containsExactly("MI-HH-001", "SUA-VM-001");
    }

    @Test
    @DisplayName("Mỗi dòng báo cáo: tồn cuối = tồn đầu + nhập - xuất + điều chỉnh")
    void closingFormula() {
        history();

        for (ReportResponse row : service.stockSummary(new ReportRequest.Period(NOV_1, NOV_30, null, null))) {
            assertThat(row.closingQty()).isEqualByComparingTo(
                    row.openingQty().add(row.inboundQty()).subtract(row.outboundQty()).add(row.netAdjustment()));
        }
    }
}
