package com.warehouse.inbound;

import static com.warehouse.support.TestData.assertAppError;
import static com.warehouse.support.TestData.assertFieldError;
import static com.warehouse.support.TestData.location;
import static com.warehouse.support.TestData.manager;
import static com.warehouse.support.TestData.milk;
import static com.warehouse.support.TestData.noodles;
import static com.warehouse.support.TestData.qty;
import static com.warehouse.support.TestData.staff;
import static com.warehouse.support.TestData.supplier;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.warehouse.dto.request.InboundOrderRequest;
import com.warehouse.dto.response.InboundOrderResponse;
import com.warehouse.entity.Batch;
import com.warehouse.entity.InboundItem;
import com.warehouse.entity.InboundOrder;
import com.warehouse.entity.Inventory;
import com.warehouse.entity.Location;
import com.warehouse.entity.Product;
import com.warehouse.entity.Supplier;
import com.warehouse.entity.User;
import com.warehouse.entity.enums.BatchStatus;
import com.warehouse.entity.enums.InboundStatus;
import com.warehouse.entity.enums.ItemCondition;
import com.warehouse.entity.enums.MovementType;
import com.warehouse.exception.ErrorCode;
import com.warehouse.service.impl.InboundOrderServiceImpl;
import com.warehouse.service.impl.ServiceFixtures;
import com.warehouse.service.impl.ServiceFixtures.Repos;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

@DisplayName("Module 5 - Nhập kho (InboundOrderServiceImpl)")
class InboundOrderServiceTest {
    static final LocalDate MFG = LocalDate.of(2026, 11, 20);
    static final LocalDate EXPIRY = LocalDate.of(2027, 6, 30);

    final Repos repos = new Repos();
    InboundOrderServiceImpl service;
    User staff;
    User manager;
    Supplier binhMinh;
    Product noodles;
    Location a0103;

    @BeforeEach
    void setUp() {
        staff = staff();
        manager = manager();
        ServiceFixtures.signIn(repos, staff);
        binhMinh = supplier(1, "Công ty TNHH Thực phẩm Bình Minh", true);
        noodles = noodles();
        noodles.getSuppliers().add(binhMinh);
        a0103 = location(3, "A-01-03", "AMBIENT");
        when(repos.suppliers.findById(1L)).thenReturn(Optional.of(binhMinh));
        when(repos.products.findById(1L)).thenReturn(Optional.of(noodles));
        when(repos.locations.findById(3L)).thenReturn(Optional.of(a0103));
        service = ServiceFixtures.inboundService(repos);
    }

    @AfterEach
    void tearDown() {
        ServiceFixtures.signOut();
    }

    // ----- Lập phiếu -----

    private static InboundOrderRequest.Write draft(BigDecimal quantity) {
        return new InboundOrderRequest.Write(1L, LocalDateTime.of(2026, 12, 5, 8, 0),
                List.of(new InboundOrderRequest.Line(1L, quantity, BigDecimal.valueOf(115000))));
    }

    @Test
    @DisplayName("Lập phiếu nhập: trạng thái Nháp, số phiếu PN-…, ghi người lập")
    void createDraft() {
        InboundOrderResponse created = service.createInbound(draft(qty(100)));

        assertThat(created.status()).isEqualTo(InboundStatus.DRAFT);
        assertThat(created.orderNo()).startsWith("PN-");
        assertThat(created.createdBy()).isEqualTo("nv_tuan");
        assertThat(created.items()).singleElement().satisfies(line -> {
            assertThat(line.qtyOrdered()).isEqualByComparingTo("100");
            assertThat(line.qtyReceived()).isEqualByComparingTo("0");
        });
    }

    @Test
    @DisplayName("Nhà cung cấp đã ngừng hoạt động thì không lập phiếu được")
    void inactiveSupplier() {
        binhMinh.setActive(false);

        assertAppError(() -> service.createInbound(draft(qty(100))), ErrorCode.INVALID_STATE, "Nhà cung cấp đã ngừng hoạt động");
    }

    @Test
    @DisplayName("SKU đã ngừng hoạt động thì không lập phiếu được")
    void inactiveProduct() {
        noodles.setActive(false);

        assertAppError(() -> service.createInbound(draft(qty(100))), ErrorCode.NOT_FOUND, "SKU không tồn tại hoặc đã ngừng hoạt động");
    }

    @Test
    @DisplayName("Số lượng dự kiến có phần lẻ bị từ chối")
    void fractionalQuantity() {
        assertFieldError(() -> service.createInbound(draft(new BigDecimal("10.5"))), "qtyOrdered");
    }

    @Test
    @DisplayName("Số lượng dự kiến bằng 0 bị từ chối")
    void zeroQuantity() {
        assertFieldError(() -> service.createInbound(draft(BigDecimal.ZERO)), "qtyOrdered");
    }

    @Test
    void rejectPastExpectedDate() {
        var request = new InboundOrderRequest.Write(1L, ServiceFixtures.NOW.minusDays(1), draft(qty(1)).items());
        assertFieldError(() -> service.createInbound(request), "expectedAt");
        verify(repos.inboundOrders, never()).save(any());
    }

    @Test
    void rejectSkuOutsideSupplierCatalog() {
        noodles.getSuppliers().clear();
        assertFieldError(() -> service.createInbound(draft(qty(1))), "productId");
        verify(repos.inboundItems, never()).saveAll(any());
    }

    @Test
    void rejectExpiredGoodAtReceiptAndConfirmation() {
        InboundItem line = line(20, noodles, 1);
        order(InboundStatus.DRAFT, line);
        LocalDate expired = ServiceFixtures.NOW.toLocalDate().minusDays(1);
        assertFieldError(() -> service.receiveInbound(12L,
                received(20, 1, ItemCondition.GOOD, "QA-EXPIRED", MFG, expired, null)), "expiryDate");
        order(InboundStatus.RECEIVED, line);
        line.setQtyReceived(qty(1));
        line.setMfgDate(MFG);
        line.setExpiryDate(expired);
        assertFieldError(() -> service.confirmInbound(12L, null), "expiryDate");
        verify(repos.batches, never()).save(any());
    }

    @Test
    void searchReferenceMatchesPartIgnoringCase() {
        InboundOrder order = order(InboundStatus.DRAFT, line(20, noodles, 1));
        // Service chuyển từ khóa thành mẫu LIKE '%…%' chữ thường rồi giao cho database.
        when(repos.inboundOrders.searchByOrderNo("%test-0012%")).thenReturn(List.of(order));
        assertThat(service.listInboundOrders("TEST-0012")).hasSize(1);
        assertThat(service.listInboundOrders("missing")).isEmpty();
        verify(repos.inboundOrders).searchByOrderNo("%missing%");
    }

    // ----- Đối chiếu hàng thực nhận -----

    private InboundOrder order(InboundStatus status, InboundItem... lines) {
        InboundOrder order = new InboundOrder();
        order.setId(12L);
        order.setOrderNo("PN-TEST-0012");
        order.setSupplier(binhMinh);
        order.setStatus(status);
        order.setCreatedBy(staff);
        when(repos.inboundOrders.findByIdForUpdate(12L)).thenReturn(Optional.of(order));
        when(repos.inboundItems.findByInboundOrderIdOrderById(12L)).thenReturn(List.of(lines));
        return order;
    }

    private static InboundItem line(long id, Product product, int ordered) {
        InboundItem line = new InboundItem();
        line.setId(id);
        line.setProduct(product);
        line.setQtyOrdered(qty(ordered));
        line.setQtyReceived(BigDecimal.ZERO);
        line.setItemCondition(ItemCondition.GOOD);
        return line;
    }

    private static InboundOrderRequest.Receive received(long lineId, int quantity, ItemCondition condition,
            String batchNo, LocalDate mfg, LocalDate expiry, String reason) {
        return new InboundOrderRequest.Receive(List.of(new InboundOrderRequest.ReceivedLine(
                lineId, 3L, qty(quantity), condition, batchNo, mfg, expiry, reason, null)));
    }

    @Test
    @DisplayName("Nhận đủ hàng: phiếu chuyển Đã nhận, mã lô chuẩn hóa chữ hoa")
    void receiveFullQuantity() {
        InboundOrder order = order(InboundStatus.DRAFT, line(20, noodles, 100));

        InboundOrderResponse result = service.receiveInbound(12L, received(20, 100, ItemCondition.GOOD, "mi2612-a", MFG, EXPIRY, null));

        assertThat(order.getStatus()).isEqualTo(InboundStatus.RECEIVED);
        assertThat(result.items()).singleElement().satisfies(line -> {
            assertThat(line.batchNo()).isEqualTo("MI2612-A");
            assertThat(line.qtyAccepted()).isEqualByComparingTo("100");
            assertThat(line.locationCode()).isEqualTo("A-01-03");
        });
    }

    @Test
    @DisplayName("Giao thiếu: ghi số thiếu và lý do chênh lệch")
    void receiveShortage() {
        order(InboundStatus.DRAFT, line(20, noodles, 100));

        InboundOrderResponse result = service.receiveInbound(12L,
                received(20, 90, ItemCondition.GOOD, "MI2612-B", MFG, EXPIRY, "NCC giao thiếu 10 thùng"));

        assertThat(result.items()).singleElement().satisfies(line -> {
            assertThat(line.qtyAccepted()).isEqualByComparingTo("90");
            assertThat(line.qtyMissing()).isEqualByComparingTo("10");
            assertThat(line.discrepancyReason()).isEqualTo("NCC giao thiếu 10 thùng");
        });
    }

    @Test
    @DisplayName("Hàng hỏng: số đạt bằng 0, toàn bộ tính là loại")
    void receiveDamaged() {
        order(InboundStatus.DRAFT, line(20, noodles, 100));

        InboundOrderResponse result = service.receiveInbound(12L, received(20, 100, ItemCondition.DAMAGED, "MI2612-C", MFG, EXPIRY, null));

        assertThat(result.items()).singleElement().satisfies(line -> {
            assertThat(line.qtyAccepted()).isEqualByComparingTo("0");
            assertThat(line.qtyRejected()).isEqualByComparingTo("100");
        });
    }

    @Test
    @DisplayName("Bỏ trống mã lô: hệ thống tự sinh theo quy tắc {SKU}-{yyMMdd ngày SX}-{STT}")
    void generatesBatchNoWhenBlank() {
        order(InboundStatus.DRAFT, line(20, noodles, 100));
        String prefix = noodles.getSkuCode() + "-" + MFG.format(java.time.format.DateTimeFormatter.ofPattern("yyMMdd")) + "-";
        when(repos.batches.existsByBatchNoIgnoreCase(prefix + "001")).thenReturn(true);

        InboundOrderResponse result = service.receiveInbound(12L, received(20, 100, ItemCondition.GOOD, " ", MFG, EXPIRY, null));

        assertThat(result.items()).singleElement().satisfies(line -> assertThat(line.batchNo()).isEqualTo(prefix + "002"));
    }

    @Test
    @DisplayName("Thực nhận khác số đặt mà không có lý do thì bị từ chối")
    void shortageNeedsReason() {
        InboundOrder order = order(InboundStatus.DRAFT, line(20, noodles, 100));

        assertFieldError(() -> service.receiveInbound(12L, received(20, 90, ItemCondition.GOOD, "MI2612-B", MFG, EXPIRY, " ")),
                "discrepancyReason");
        assertThat(order.getStatus()).isEqualTo(InboundStatus.DRAFT);
    }

    @Test
    @DisplayName("Phiếu đã nhận có chênh lệch nhưng thiếu lý do thì không duyệt được")
    void confirmBlockedWithoutReason() {
        InboundItem line = receivedLine(noodles, a0103, "MI2612-A");
        line.setQtyReceived(qty(90));
        order(InboundStatus.RECEIVED, line);

        assertAppError(() -> service.confirmInbound(12L, placement(3L)), ErrorCode.INVALID_STATE,
                "Dòng MI-HH-001 có số thực nhận khác số đặt nhưng chưa có lý do. Cần đối chiếu lại trước khi duyệt");
        verify(repos.inventory, never()).save(any());
    }

    @Test
    @DisplayName("SKU có hạn dùng mà bỏ trống hạn dùng thì báo lỗi")
    void missingExpiry() {
        order(InboundStatus.DRAFT, line(20, noodles, 100));

        assertAppError(() -> service.receiveInbound(12L, received(20, 100, ItemCondition.GOOD, "MI2612-A", MFG, null, null)),
                ErrorCode.VALIDATION_ERROR, "Cần hạn dùng của MI-HH-001");
    }

    @Test
    @DisplayName("Hạn dùng trước ngày sản xuất thì báo lỗi")
    void expiryBeforeManufacture() {
        order(InboundStatus.DRAFT, line(20, noodles, 100));

        assertAppError(() -> service.receiveInbound(12L,
                        received(20, 100, ItemCondition.GOOD, "MI2612-A", MFG, LocalDate.of(2026, 11, 1), null)),
                ErrorCode.VALIDATION_ERROR, "Hạn dùng phải từ ngày sản xuất trở đi");
    }

    @Test
    @DisplayName("Phải đối chiếu đủ mọi dòng của phiếu")
    void mustReceiveEveryLine() {
        order(InboundStatus.DRAFT, line(20, noodles, 100), line(21, milk(), 50));

        assertAppError(() -> service.receiveInbound(12L, received(20, 100, ItemCondition.GOOD, "MI2612-A", MFG, EXPIRY, null)),
                ErrorCode.VALIDATION_ERROR, "Cần đối chiếu đủ từng dòng của phiếu");
    }

    // ----- Xác nhận nhập kho -----

    private InboundItem receivedLine(Product product, Location location, String batchNo) {
        InboundItem line = line(20, product, 100);
        line.setQtyReceived(qty(100));
        line.setProposedBatchNo(batchNo);
        line.setLocation(location);
        line.setMfgDate(MFG);
        line.setExpiryDate(EXPIRY);
        return line;
    }

    private static InboundOrderRequest.Placements placement(long locationId) {
        return new InboundOrderRequest.Placements(List.of(new InboundOrderRequest.Placement(20L, locationId, null)));
    }

    @Test
    @DisplayName("Xác nhận nhập: tạo lô mới, cộng tồn tại ô và ghi sổ biến động loại Nhập")
    void confirmPostsStock() {
        ServiceFixtures.signIn(repos, manager);
        InboundOrder order = order(InboundStatus.RECEIVED, receivedLine(noodles, a0103, "MI2612-A"));
        when(repos.batches.save(any(Batch.class))).thenAnswer(call -> {
            Batch batch = call.getArgument(0);
            batch.setId(99L);
            return batch;
        });

        service.confirmInbound(12L, placement(3L));

        ArgumentCaptor<Inventory> stock = ArgumentCaptor.forClass(Inventory.class);
        verify(repos.inventory).save(stock.capture());
        assertThat(stock.getValue().getQtyOnHand()).isEqualByComparingTo("100");
        assertThat(stock.getValue().getBatch().getStatus()).isEqualTo(BatchStatus.OK);
        assertThat(order.getStatus()).isEqualTo(InboundStatus.CONFIRMED);
        assertThat(order.getConfirmedBy()).isSameAs(manager);
        verify(repos.movements).append(eq(99L), isNull(), eq(3L), eq(MovementType.IN), eq("PN-TEST-0012"),
                eq(qty(100)), eq(manager.getId()), any(), isNull(), isNull());
    }

    @Test
    @DisplayName("Xác nhận phiếu đã xác nhận: báo lỗi, không cộng tồn lần hai")
    void confirmTwice() {
        order(InboundStatus.CONFIRMED, receivedLine(noodles, a0103, "MI2612-A"));

        assertAppError(() -> service.confirmInbound(12L, placement(3L)), ErrorCode.ALREADY_CONFIRMED, "Phiếu nhập đã được xác nhận");
        verify(repos.inventory, never()).save(any());
    }

    @Test
    @DisplayName("Chưa đối chiếu hàng thì chưa được xác nhận")
    void confirmBeforeReceiving() {
        order(InboundStatus.DRAFT, line(20, noodles, 100));

        assertAppError(() -> service.confirmInbound(12L, null), ErrorCode.INVALID_STATE, "Cần nhận hàng trước khi xác nhận nhập kho");
    }

    @Test
    @DisplayName("Hàng lạnh xếp vào ô hàng khô: báo sai điều kiện bảo quản, không ghi sổ")
    void wrongStorageCondition() {
        Location a0101 = location(1, "A-01-01", "AMBIENT");
        when(repos.locations.findById(1L)).thenReturn(Optional.of(a0101));
        order(InboundStatus.RECEIVED, receivedLine(milk(), a0101, "SUA2612-T"));

        assertAppError(() -> service.confirmInbound(12L, placement(1L)),
                ErrorCode.INVALID_DESTINATION, "Ô A-01-01 không hoạt động hoặc sai điều kiện bảo quản");
        verify(repos.movements, never()).append(anyLong(), any(), any(), any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("Xếp vào ô đang khóa: báo ô bị khóa")
    void lockedLocation() {
        Location a0202 = location(6, "A-02-02", "AMBIENT");
        a0202.setLocked(true);
        when(repos.locations.findById(6L)).thenReturn(Optional.of(a0202));
        order(InboundStatus.RECEIVED, receivedLine(noodles, a0202, "MI2612-A"));

        assertAppError(() -> service.confirmInbound(12L, placement(6L)), ErrorCode.LOCATION_LOCKED, "Ô A-02-02 đang bị khóa");
    }
}
