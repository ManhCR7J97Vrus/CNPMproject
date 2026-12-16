package com.warehouse.inventory;

import static com.warehouse.support.TestData.batch;
import static com.warehouse.support.TestData.location;
import static com.warehouse.support.TestData.milk;
import static com.warehouse.support.TestData.noodles;
import static com.warehouse.support.TestData.product;
import static com.warehouse.support.TestData.stock;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.warehouse.dto.request.InventoryRequest;
import com.warehouse.dto.response.InventoryResponse;
import com.warehouse.entity.Inventory;
import com.warehouse.entity.Location;
import com.warehouse.entity.enums.BatchStatus;
import com.warehouse.service.impl.InventoryServiceImpl;
import com.warehouse.service.impl.ServiceFixtures;
import com.warehouse.service.impl.ServiceFixtures.Repos;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Module 8 - Tra cứu tồn kho (InventoryServiceImpl)")
class InventoryServiceTest {
    static final InventoryRequest.Search ALL = new InventoryRequest.Search(null, null, null, null, null, null, null);

    final Repos repos = new Repos();
    InventoryServiceImpl service;

    @BeforeEach
    void setUp() {
        Inventory mi = stock(1, batch(1, noodles(), "MI2509-A", LocalDate.of(2027, 4, 30), BatchStatus.OK),
                location(1, "A-01-01", "AMBIENT"), 500, 60);
        Inventory expiredMilk = stock(3, batch(3, milk(), "SUA2611-A", LocalDate.of(2026, 11, 28), BatchStatus.OK),
                location(7, "B-01-01", "COLD"), 280, 80);
        Inventory damaged = stock(10, batch(9, product(8, "BQ-CS-001", "Bánh quy bơ", "AMBIENT", true, 30, 60),
                "BQ2509-A", LocalDate.of(2026, 12, 5), BatchStatus.DAMAGED), location(4, "A-01-04", "AMBIENT"), 180, 0);
        Location a0102 = location(2, "A-01-02", "AMBIENT");
        Inventory empty = stock(20, batch(20, noodles(), "MI-RONG", LocalDate.of(2027, 1, 1), BatchStatus.OK), a0102, 0, 0);
        when(repos.inventory.findAll()).thenReturn(List.of(mi, expiredMilk, damaged, empty));
        service = ServiceFixtures.inventoryService(repos);
    }

    private InventoryResponse row(String batchNo) {
        return service.listInventory(ALL).stream().filter(r -> r.batchNo().equals(batchNo)).findFirst().orElseThrow();
    }

    @Test
    @DisplayName("Tồn khả dụng = tồn thực - số đang giữ (MI2509-A: 500 - 60 = 440)")
    void availableIsOnHandMinusReserved() {
        InventoryResponse mi = row("MI2509-A");

        assertThat(mi.qtyAvailable()).isEqualByComparingTo("440");
        assertThat(mi.eligible()).isTrue();
    }

    @Test
    @DisplayName("Lô đã quá hạn dùng thì khả dụng bằng 0 và không được cấp phát")
    void expiredBatchNotAvailable() {
        InventoryResponse milk = row("SUA2611-A");

        assertThat(milk.qtyAvailable()).isEqualByComparingTo("0");
        assertThat(milk.eligible()).isFalse();
    }

    @Test
    @DisplayName("Lô hỏng thì khả dụng bằng 0")
    void damagedBatchNotAvailable() {
        assertThat(row("BQ2509-A").qtyAvailable()).isEqualByComparingTo("0");
    }

    @Test
    @DisplayName("Dòng tồn bằng 0 không hiển thị")
    void zeroRowsHidden() {
        assertThat(service.listInventory(ALL)).extracting(InventoryResponse::batchNo).doesNotContain("MI-RONG");
    }

    @Test
    @DisplayName("Lọc theo mã lô dùng mẫu LIKE '%…%' chữ thường; tổng cộng tính đúng")
    void filterAndSummarize() {
        Inventory mi = repos.inventory.findAll().get(0);
        when(repos.inventory.searchText(null, "%mi2509%", null, null)).thenReturn(List.of(mi));

        InventoryResponse.Summary summary = service.summarize(
                new InventoryRequest.Search(null, null, null, null, "MI2509", null, null));

        assertThat(summary.items()).extracting(InventoryResponse::batchNo).containsExactly("MI2509-A");
        assertThat(summary.qtyOnHand()).isEqualByComparingTo("500");
        assertThat(summary.qtyReserved()).isEqualByComparingTo("60");
        assertThat(summary.qtyAvailable()).isEqualByComparingTo("440");
    }

    @Test
    @DisplayName("Ký tự % và _ người dùng nhập được escape, không trả về mọi dòng")
    void wildcardsEscaped() {
        assertThat(service.listInventory(new InventoryRequest.Search(null, null, null, "%_", null, null, null))).isEmpty();
        org.mockito.Mockito.verify(repos.inventory).searchText("%!%!_%", null, null, null);
    }

    @Test
    @DisplayName("Từ khóa không khớp thì không có dòng nào, tổng bằng 0")
    void noMatch() {
        InventoryResponse.Summary summary = service.summarize(
                new InventoryRequest.Search(null, null, null, "XYZ999", null, null, null));

        assertThat(summary.items()).isEmpty();
        assertThat(summary.qtyOnHand()).isEqualByComparingTo("0");
    }
}
