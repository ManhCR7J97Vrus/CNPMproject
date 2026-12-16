package com.warehouse.outbound;

import static com.warehouse.support.TestData.assertAppError;
import static com.warehouse.support.TestData.assertFieldError;
import static com.warehouse.support.TestData.batch;
import static com.warehouse.support.TestData.beef;
import static com.warehouse.support.TestData.customer;
import static com.warehouse.support.TestData.location;
import static com.warehouse.support.TestData.manager;
import static com.warehouse.support.TestData.milk;
import static com.warehouse.support.TestData.noodles;
import static com.warehouse.support.TestData.principal;
import static com.warehouse.support.TestData.product;
import static com.warehouse.support.TestData.qty;
import static com.warehouse.support.TestData.staff;
import static com.warehouse.support.TestData.stock;
import static com.warehouse.support.TestData.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.warehouse.dto.request.OutboundOrderRequest;
import com.warehouse.dto.response.OutboundOrderResponse;
import com.warehouse.entity.Batch;
import com.warehouse.entity.Inventory;
import com.warehouse.entity.OutboundItem;
import com.warehouse.entity.OutboundOrder;
import com.warehouse.entity.Product;
import com.warehouse.entity.User;
import com.warehouse.entity.enums.BatchStatus;
import com.warehouse.entity.enums.MovementType;
import com.warehouse.entity.enums.OutboundStatus;
import com.warehouse.entity.enums.Priority;
import com.warehouse.entity.enums.Role;
import com.warehouse.event.OutboundApprovedEvent;
import com.warehouse.exception.ErrorCode;
import com.warehouse.service.impl.OutboundOrderServiceImpl;
import com.warehouse.service.impl.ServiceFixtures;
import com.warehouse.service.impl.ServiceFixtures.Repos;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

@DisplayName("Module 6 - Xuất kho (OutboundOrderServiceImpl)")
class OutboundOrderServiceTest {
    final Repos repos = new Repos();
    final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    OutboundOrderServiceImpl service;
    User customer;
    Product noodles;
    Product milk;
    Product beef;
    Inventory miA0101;
    Inventory suaExpired;
    Inventory suaFresh;
    Inventory boC0101;

    @BeforeEach
    void setUp() {
        customer = customer();
        ServiceFixtures.knows(repos, customer);
        ServiceFixtures.signIn(repos, manager());
        noodles = noodles();
        milk = milk();
        beef = beef();
        // Dữ liệu tồn giống backupdata.sql; ngày test là 01/12/2026 nên lô SUA2611-A (HSD 28/11) đã hết hạn.
        miA0101 = stock(1, batch(1, noodles, "MI2509-A", LocalDate.of(2027, 4, 30), BatchStatus.OK),
                location(1, "A-01-01", "AMBIENT"), 500, 60);
        suaExpired = stock(3, batch(3, milk, "SUA2611-A", LocalDate.of(2026, 11, 28), BatchStatus.OK),
                location(7, "B-01-01", "COLD"), 280, 80);
        suaFresh = stock(4, batch(4, milk, "SUA2611-B", LocalDate.of(2026, 12, 20), BatchStatus.OK),
                location(8, "B-01-02", "COLD"), 400, 0);
        boC0101 = stock(7, batch(6, beef, "BO2509-A", LocalDate.of(2027, 2, 1), BatchStatus.OK),
                location(10, "C-01-01", "FROZEN"), 200, 40);
        stockOf(noodles, miA0101);
        stockOf(milk, suaExpired, suaFresh);
        stockOf(beef, boC0101);
        when(repos.products.findById(1L)).thenReturn(Optional.of(noodles));
        service = ServiceFixtures.outboundService(repos, events);
    }

    @AfterEach
    void tearDown() {
        ServiceFixtures.signOut();
    }

    private void stockOf(Product product, Inventory... rows) {
        when(repos.inventory.findByBatchProductIdAndQtyOnHandGreaterThan(eq(product.getId()), any())).thenReturn(List.of(rows));
        when(repos.inventory.findByBatchProductIdAndQtyOnHandGreaterThanForUpdate(eq(product.getId()), any())).thenReturn(List.of(rows));
        for (Inventory row : rows) {
            when(repos.inventory.findByIdForUpdate(row.getId())).thenReturn(Optional.of(row));
        }
    }

    private OutboundOrder order(long id, OutboundStatus status, OutboundItem... lines) {
        OutboundOrder order = new OutboundOrder();
        order.setId(id);
        order.setOrderNo("PX-TEST-" + id);
        order.setCustomer(customer);
        order.setStatus(status);
        order.setPriority(Priority.STANDARD);
        when(repos.outboundOrders.findById(id)).thenReturn(Optional.of(order));
        when(repos.outboundOrders.findByIdForUpdate(id)).thenReturn(Optional.of(order));
        when(repos.outboundItems.findByOutboundOrderIdOrderById(id)).thenReturn(List.of(lines));
        return order;
    }

    private static OutboundItem item(long id, Product product, int requested) {
        OutboundItem item = new OutboundItem();
        item.setId(id);
        item.setProduct(product);
        item.setQtyRequested(qty(requested));
        item.setQtyPicked(qty(0));
        item.setQtyReserved(qty(0));
        return item;
    }

    private static OutboundItem reservedItem(long id, Inventory row, int reserved, int picked) {
        OutboundItem item = item(id, row.getBatch().getProduct(), reserved);
        item.setInventory(row);
        item.setQtyReserved(qty(reserved));
        item.setQtyPicked(qty(picked));
        return item;
    }

    // ----- Khách hàng tạo đơn -----

    private static OutboundOrderRequest.Create create(LocalDateTime deadline, OutboundOrderRequest.Line... lines) {
        return new OutboundOrderRequest.Create(Priority.STANDARD, deadline, " 12 Nguyễn Trãi, Thanh Xuân, Hà Nội ", List.of(lines));
    }

    @Test
    @DisplayName("Khách tạo đơn: trạng thái Chờ duyệt, mã DX-…, gộp các dòng cùng SKU")
    @SuppressWarnings("unchecked")
    void createOrderMergesLines() {
        OutboundOrderResponse created = service.createOrder(create(LocalDateTime.of(2026, 12, 10, 17, 0),
                new OutboundOrderRequest.Line(1L, qty(20)), new OutboundOrderRequest.Line(1L, qty(30))), principal(customer));

        ArgumentCaptor<List<OutboundItem>> lines = ArgumentCaptor.forClass(List.class);
        verify(repos.outboundItems).saveAll(lines.capture());
        assertThat(created.status()).isEqualTo(OutboundStatus.NEW);
        assertThat(created.orderNo()).startsWith("DX-");
        assertThat(created.shippingAddress()).isEqualTo("12 Nguyễn Trãi, Thanh Xuân, Hà Nội");
        assertThat(lines.getValue()).singleElement().satisfies(line -> assertThat(line.getQtyRequested()).isEqualByComparingTo("50"));
    }

    @Test
    @DisplayName("Hạn giao đã qua thì không tạo được đơn")
    void pastDeadline() {
        assertAppError(() -> service.createOrder(create(LocalDateTime.of(2026, 11, 30, 8, 0),
                        new OutboundOrderRequest.Line(1L, qty(50))), principal(customer)),
                ErrorCode.VALIDATION_ERROR, "Hạn giao đã qua");
    }

    @Test
    @DisplayName("SKU đã ngừng hoạt động thì không đặt được")
    void inactiveProduct() {
        noodles.setActive(false);

        assertAppError(() -> service.createOrder(create(null, new OutboundOrderRequest.Line(1L, qty(50))), principal(customer)),
                ErrorCode.NOT_FOUND, "SKU không tồn tại hoặc đã ngừng hoạt động");
    }

    @Test
    @DisplayName("Khách hàng không xem được đơn của khách khác")
    void customerCannotSeeOthersOrder() {
        OutboundOrder others = order(2, OutboundStatus.HANDED_OVER);
        others.setCustomer(user(8, "kh_baolam", "Cửa hàng Bách Hóa Bảo Lâm", Role.CUSTOMER));

        assertAppError(() -> service.getOrder(2L, principal(customer)), ErrorCode.NOT_FOUND, "Không tìm thấy đơn");
    }

    // ----- Quản lý duyệt đơn -----

    @Test
    @DisplayName("Đề xuất FEFO: lấy lô hạn gần nhất còn dùng được, bỏ lô đã hết hạn, chưa giữ tồn")
    void suggestionUsesFefoAndSkipsExpired() {
        order(11, OutboundStatus.NEW, item(12, milk, 300));

        OutboundOrderResponse.Plan plan = service.suggest(11L);

        assertThat(plan.shortages()).isEmpty();
        assertThat(plan.allocations()).singleElement().satisfies(allocation -> {
            assertThat(allocation.batchNo()).isEqualTo("SUA2611-B");
            assertThat(allocation.qtyRequested()).isEqualByComparingTo("300");
        });
        assertThat(suaFresh.getQtyReserved()).isEqualByComparingTo("0");
        verify(repos.movements, never()).append(anyLong(), any(), any(), any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("Duyệt đơn: giữ tồn, ghi sổ Giữ chỗ và phát đúng một sự kiện")
    void approveReservesStock() {
        OutboundItem line = item(30, noodles, 50);
        OutboundOrder order = order(13, OutboundStatus.NEW, line);

        service.approveOrder(13L);

        assertThat(order.getStatus()).isEqualTo(OutboundStatus.APPROVED);
        assertThat(order.getApprovedBy().getUsername()).isEqualTo("ql_hoa");
        assertThat(miA0101.getQtyReserved()).isEqualByComparingTo("110");
        assertThat(line.getInventory()).isSameAs(miA0101);
        assertThat(line.getQtyReserved()).isEqualByComparingTo("50");
        verify(repos.movements).append(eq(1L), eq(1L), isNull(), eq(MovementType.RESERVE), eq("PX-TEST-13"),
                eq(qty(50)), eq(2L), any(), isNull(), isNull());
        verify(events).publishEvent(new OutboundApprovedEvent(13L, "PX-TEST-13", 2L));
        verifyNoMoreInteractions(events);
    }

    @Test
    @DisplayName("Duyệt đơn vượt tồn khả dụng: báo SKU thiếu bao nhiêu, không giữ tồn")
    void approveWithShortage() {
        OutboundOrder order = order(14, OutboundStatus.NEW, item(40, beef, 1000));

        assertAppError(() -> service.approveOrder(14L), ErrorCode.INSUFFICIENT_STOCK, "BO-DL-001 thiếu 840");
        assertThat(order.getStatus()).isEqualTo(OutboundStatus.NEW);
        assertThat(boC0101.getQtyReserved()).isEqualByComparingTo("40");
        verifyNoInteractions(events);
    }

    @Test
    @DisplayName("Lô hết hạn theo trạng thái không được đề xuất xuất kho")
    void expiredBatchIsNotSuggested() {
        Product yogurt = product(4, "SCH-VM-001", "Sữa chua ăn (lốc 4 hộp)", "COLD", true, 5, 100);
        Batch expired = batch(5, yogurt, "SCH2610-A", LocalDate.of(2026, 11, 10), BatchStatus.EXPIRED);
        stockOf(yogurt, stock(6, expired, location(9, "B-01-03", "COLD"), 150, 0));
        order(15, OutboundStatus.NEW, item(50, yogurt, 20));

        OutboundOrderResponse.Plan plan = service.suggest(15L);

        assertThat(plan.allocations()).isEmpty();
        assertThat(plan.shortages()).singleElement().satisfies(shortage -> {
            assertThat(shortage.skuCode()).isEqualTo("SCH-VM-001");
            assertThat(shortage.missing()).isEqualByComparingTo("20");
        });
    }

    @Test
    @DisplayName("Đơn đã duyệt thì không duyệt lại được")
    void approveTwice() {
        order(16, OutboundStatus.APPROVED, item(60, noodles, 50));

        assertAppError(() -> service.approveOrder(16L), ErrorCode.INVALID_STATE, "Đơn không còn chờ duyệt");
        verifyNoInteractions(events);
    }

    // ----- Nhân viên lấy hàng, đóng gói -----

    private static OutboundOrderRequest.Pick pick(long itemId, long inventoryId, int quantity) {
        return new OutboundOrderRequest.Pick(List.of(new OutboundOrderRequest.PickedLine(itemId, inventoryId, qty(quantity), null, null)));
    }

    @Test
    @DisplayName("Ghi số lấy: đơn chuyển Đang lấy hàng")
    void pickMovesToPicking() {
        ServiceFixtures.signIn(repos, staff());
        OutboundItem line = reservedItem(30, miA0101, 50, 0);
        OutboundOrder order = order(13, OutboundStatus.APPROVED, line);

        service.pickOrder(13L, pick(30, 1, 30));

        assertThat(order.getStatus()).isEqualTo(OutboundStatus.PICKING);
        assertThat(line.getQtyPicked()).isEqualByComparingTo("30");
    }

    @Test
    @DisplayName("Lấy vượt số đã giữ thì báo vượt bao nhiêu")
    void pickMoreThanReserved() {
        order(13, OutboundStatus.PICKING, reservedItem(30, miA0101, 50, 30));

        assertAppError(() -> service.pickOrder(13L, pick(30, 1, 30)), ErrorCode.VALIDATION_ERROR, "Vượt số đã giữ 10");
    }

    @Test
    @DisplayName("Lấy ở lô/ô khác với dòng được phân bổ thì bị từ chối")
    void pickFromWrongStock() {
        order(13, OutboundStatus.APPROVED, reservedItem(30, miA0101, 50, 0));

        assertFieldError(() -> service.pickOrder(13L, pick(30, 999, 10)), "inventoryId");
    }

    @Test
    @DisplayName("Chưa lấy đủ thì chưa đóng gói được")
    void packBeforeFullyPicked() {
        order(13, OutboundStatus.PICKING, reservedItem(30, miA0101, 50, 30));

        assertAppError(() -> service.packOrder(13L), ErrorCode.INVALID_STATE, "Cần lấy đủ số đã giữ trước khi đóng gói");
    }

    @Test
    @DisplayName("Lấy đủ thì đóng gói được")
    void packWhenFullyPicked() {
        OutboundOrder order = order(13, OutboundStatus.PICKING, reservedItem(30, miA0101, 50, 50));

        service.packOrder(13L);

        assertThat(order.getStatus()).isEqualTo(OutboundStatus.PACKED);
    }

    // ----- Hủy đơn -----

    @Test
    @DisplayName("Hủy đơn đã duyệt: trả lại đúng số đang giữ và lưu lý do")
    void cancelReleasesReservation() {
        suaFresh.setQtyReserved(qty(300));
        OutboundItem line = reservedItem(12, suaFresh, 300, 0);
        OutboundOrder order = order(11, OutboundStatus.APPROVED, line);

        service.cancelOrder(11L, new OutboundOrderRequest.Cancel("Khách đổi kế hoạch nhập hàng"));

        assertThat(order.getStatus()).isEqualTo(OutboundStatus.CANCELLED);
        assertThat(order.getCancelReason()).isEqualTo("Khách đổi kế hoạch nhập hàng");
        assertThat(suaFresh.getQtyReserved()).isEqualByComparingTo("0");
        assertThat(line.getQtyReserved()).isEqualByComparingTo("0");
        verify(repos.movements).append(eq(4L), isNull(), eq(8L), eq(MovementType.RELEASE), eq("PX-TEST-11"),
                eq(qty(300)), eq(2L), any(), isNull(), isNull());
    }

    @Test
    @DisplayName("Đơn đã bàn giao thì không hủy được")
    void cannotCancelHandedOver() {
        order(1, OutboundStatus.HANDED_OVER);

        assertAppError(() -> service.cancelOrder(1L, new OutboundOrderRequest.Cancel("Thử hủy")),
                ErrorCode.INVALID_STATE, "Hàng đã bàn giao, không thể hủy đơn");
    }

    @Test
    @DisplayName("Hủy đơn phải có lý do")
    void cancelNeedsReason() {
        order(17, OutboundStatus.NEW, item(70, noodles, 10));

        assertFieldError(() -> service.cancelOrder(17L, new OutboundOrderRequest.Cancel("   ")), "reason");
    }

    @Test
    @DisplayName("Khách tự hủy đơn NEW của mình; lý do ghi rõ khách hủy")
    void customerCancelsOwnNewOrder() {
        OutboundOrder order = order(17, OutboundStatus.NEW, item(70, noodles, 10));

        service.cancelOrder(17L, new OutboundOrderRequest.Cancel("Đổi kế hoạch"), principal(customer));

        assertThat(order.getStatus()).isEqualTo(OutboundStatus.CANCELLED);
        assertThat(order.getCancelReason()).isEqualTo("Khách hủy: Đổi kế hoạch");
    }

    @Test
    @DisplayName("Khách không hủy được đơn đã duyệt")
    void customerCannotCancelApproved() {
        order(11, OutboundStatus.APPROVED, reservedItem(12, suaFresh, 300, 0));

        assertAppError(() -> service.cancelOrder(11L, new OutboundOrderRequest.Cancel("Thử"), principal(customer)),
                ErrorCode.INVALID_STATE, "Đơn đã được kho duyệt, khách hàng không tự hủy được. Cần liên hệ quản lý kho");
    }

    @Test
    @DisplayName("Khách hủy đơn của khách khác thì báo không tìm thấy")
    void customerCannotCancelOthersOrder() {
        User other = user(8, "kh_khac", "Khách khác", Role.CUSTOMER);
        ServiceFixtures.knows(repos, other);
        order(17, OutboundStatus.NEW, item(70, noodles, 10));

        assertAppError(() -> service.cancelOrder(17L, new OutboundOrderRequest.Cancel("Thử"), principal(other)),
                ErrorCode.NOT_FOUND, "Không tìm thấy đơn");
    }
}
