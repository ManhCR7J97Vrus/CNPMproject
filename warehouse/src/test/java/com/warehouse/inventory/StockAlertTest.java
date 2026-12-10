package com.warehouse.inventory;

import static com.warehouse.support.TestData.assertAppError;
import static com.warehouse.support.TestData.batch;
import static com.warehouse.support.TestData.location;
import static com.warehouse.support.TestData.milk;
import static com.warehouse.support.TestData.noodles;
import static com.warehouse.support.TestData.product;
import static com.warehouse.support.TestData.stock;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.warehouse.dto.response.BatchResponse;
import com.warehouse.entity.Product;
import com.warehouse.entity.enums.BatchStatus;
import com.warehouse.exception.ErrorCode;
import com.warehouse.service.impl.BatchServiceImpl;
import com.warehouse.service.impl.ServiceFixtures;
import com.warehouse.service.impl.ServiceFixtures.Repos;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Module 8 - Cảnh báo tồn thấp và hạn dùng (BatchServiceImpl), ngày 01/12/2026")
class StockAlertTest {
    static final String RANGE = "Số ngày phải từ 0 đến 3650";

    final Repos repos = new Repos();
    BatchServiceImpl service;

    @BeforeEach
    void setUp() {
        Product noodles = noodles();                                                   // tối thiểu 50
        Product oil = product(2, "DAU-NA-001", "Dầu ăn Neptune 1L", "AMBIENT", true, 90, 100);
        Product yogurt = product(4, "SCH-VM-001", "Sữa chua ăn", "COLD", true, 5, 100);
        Product biscuits = product(8, "BQ-CS-001", "Bánh quy bơ hộp 400g", "AMBIENT", true, 30, 60);
        Product rice = product(9, "GAO-ST-001", "Gạo ST25 túi 5kg", "AMBIENT", true, 120, 150);
        Product stopped = product(16, "NGUNG-001", "SKU đã ngừng", "AMBIENT", false, 30, 999);
        stopped.setActive(false);
        when(repos.products.findAll()).thenReturn(List.of(noodles, oil, yogurt, biscuits, rice, stopped));
        when(repos.inventory.findByQtyOnHandGreaterThan(any())).thenReturn(List.of(
                stock(1, batch(1, noodles, "MI2509-A", LocalDate.of(2027, 4, 30), BatchStatus.OK), location(1, "A-01-01", "AMBIENT"), 500, 60),
                stock(2, batch(2, oil, "DAU2508-B", LocalDate.of(2027, 8, 15), BatchStatus.OK), location(2, "A-01-02", "AMBIENT"), 300, 50),
                stock(6, batch(5, yogurt, "SCH2610-A", LocalDate.of(2026, 11, 10), BatchStatus.EXPIRED), location(9, "B-01-03", "COLD"), 150, 0),
                stock(10, batch(9, biscuits, "BQ2509-A", LocalDate.of(2026, 12, 5), BatchStatus.DAMAGED), location(4, "A-01-04", "AMBIENT"), 180, 0),
                stock(4, batch(4, milk(), "SUA2611-B", LocalDate.of(2026, 12, 20), BatchStatus.OK), location(8, "B-01-02", "COLD"), 400, 0)));
        service = ServiceFixtures.batchService(repos);
    }

    @Test
    @DisplayName("SKU dưới tồn tối thiểu: tính theo tồn khả dụng, bỏ qua SKU ngừng hoạt động")
    void lowStock() {
        assertThat(service.lowStockAlerts()).extracting(BatchResponse.LowStock::skuCode)
                .containsExactly("BQ-CS-001", "GAO-ST-001", "SCH-VM-001");
    }

    @Test
    @DisplayName("Sắp hết hạn theo số ngày cảnh báo của từng SKU: có BQ2509-A, không có SUA2611-B")
    void expiringByProductSetting() {
        assertThat(service.expiringAlerts(null)).extracting(BatchResponse::batchNo)
                .contains("BQ2509-A").doesNotContain("SUA2611-B", "MI2509-A");
    }

    @Test
    @DisplayName("Chỉ định 30 ngày loại lô đã hết hạn, sắp xếp theo hạn dùng")
    void expiringWithinGivenDays() {
        assertThat(service.expiringAlerts(30)).extracting(BatchResponse::batchNo)
                .containsExactly("BQ2509-A", "SUA2611-B");
    }

    @Test
    @DisplayName("Lô đã quá hạn được báo trạng thái Hết hạn")
    void expiredBatchStatus() {
        BatchResponse yogurt = service.alerts().expired().stream()
                .filter(b -> b.batchNo().equals("SCH2610-A")).findFirst().orElseThrow();

        assertThat(yogurt.status()).isEqualTo(BatchStatus.EXPIRED);
    }

    @Test
    void expiringAndExpiredAlertsAgree() {
        assertThat(service.expiringAlerts(null)).isEqualTo(service.alerts().expiring());
        assertThat(service.expiringAlerts(0)).isEmpty();
    }

    @Test
    @DisplayName("Số ngày cảnh báo ngoài khoảng 0 - 3650 thì báo lỗi")
    void daysOutOfRange() {
        assertAppError(() -> service.expiringAlerts(-1), ErrorCode.VALIDATION_ERROR, RANGE);
        assertAppError(() -> service.expiringAlerts(3651), ErrorCode.VALIDATION_ERROR, RANGE);
    }
}
