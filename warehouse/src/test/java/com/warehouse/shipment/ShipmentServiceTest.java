package com.warehouse.shipment;

import static com.warehouse.support.TestData.assertAppError;
import static com.warehouse.support.TestData.assertFieldError;
import static com.warehouse.support.TestData.batch;
import static com.warehouse.support.TestData.customer;
import static com.warehouse.support.TestData.driver;
import static com.warehouse.support.TestData.location;
import static com.warehouse.support.TestData.manager;
import static com.warehouse.support.TestData.noodles;
import static com.warehouse.support.TestData.principal;
import static com.warehouse.support.TestData.qty;
import static com.warehouse.support.TestData.staff;
import static com.warehouse.support.TestData.stock;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.warehouse.dto.request.OutboundOrderRequest;
import com.warehouse.dto.request.ShipmentRequest;
import com.warehouse.dto.response.ShipmentResponse;
import com.warehouse.entity.Inventory;
import com.warehouse.entity.OutboundItem;
import com.warehouse.entity.OutboundOrder;
import com.warehouse.entity.Shipment;
import com.warehouse.entity.User;
import com.warehouse.entity.enums.BatchStatus;
import com.warehouse.entity.enums.MovementType;
import com.warehouse.entity.enums.OutboundStatus;
import com.warehouse.entity.enums.Priority;
import com.warehouse.entity.enums.ShipmentStatus;
import com.warehouse.exception.ErrorCode;
import com.warehouse.service.impl.OutboundOrderServiceImpl;
import com.warehouse.service.impl.ServiceFixtures;
import com.warehouse.service.impl.ServiceFixtures.Repos;
import com.warehouse.service.impl.ShipmentServiceImpl;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

@DisplayName("Module 7 - Vận chuyển (ShipmentServiceImpl + bàn giao đơn)")
class ShipmentServiceTest {
    final Repos repos = new Repos();
    ShipmentServiceImpl shipments;
    User manager;
    User driver;
    OutboundOrder order;

    @BeforeEach
    void setUp() {
        manager = manager();
        driver = driver();
        ServiceFixtures.knows(repos, manager);
        ServiceFixtures.knows(repos, driver);
        ServiceFixtures.knows(repos, staff());
        order = new OutboundOrder();
        order.setId(14L);
        order.setOrderNo("DX-TEST-14");
        order.setCustomer(customer());
        order.setPriority(Priority.STANDARD);
        order.setStatus(OutboundStatus.PACKED);
        when(repos.outboundOrders.findByIdForUpdate(14L)).thenReturn(Optional.of(order));
        shipments = ServiceFixtures.shipmentService(repos);
    }

    @AfterEach
    void tearDown() {
        ServiceFixtures.signOut();
    }

    private static ShipmentRequest.Create assign(long driverId, String tracking) {
        return new ShipmentRequest.Create(14L, "NOIBO", driverId, tracking);
    }

    private Shipment shipment(long id, ShipmentStatus status, String driverKey) {
        Shipment shipment = new Shipment();
        shipment.setId(id);
        shipment.setOutboundOrder(order);
        shipment.setStatus(status);
        shipment.setDriverName(driverKey);
        shipment.setDriver(driverKey.equals("@user:tx_son") ? driver : com.warehouse.support.TestData.user(13, "tx_binh", "Trịnh Quốc Bình", com.warehouse.entity.enums.Role.DRIVER));
        return shipment;
    }

    // ----- Phân công chuyến -----

    @Test
    @DisplayName("Phân công chuyến: trạng thái Đã phân công, lưu khóa tài khoản tài xế, hiển thị tên tài xế")
    void assignShipment() {
        ShipmentResponse created = shipments.create(assign(12, "VT260011"), principal(manager));

        ArgumentCaptor<Shipment> saved = ArgumentCaptor.forClass(Shipment.class);
        verify(repos.shipments).save(saved.capture());
        assertThat(created.status()).isEqualTo(ShipmentStatus.ASSIGNED);
        assertThat(created.driverName()).isEqualTo("Nguyễn Hữu Sơn");
        assertThat(created.driverPhone()).isEqualTo("0923000012");
        assertThat(saved.getValue().getDriver().getId()).isEqualTo(driver.getId());
        assertThat(saved.getValue().getDriverName()).isEqualTo(driver.getFullName());
    }

    @Test
    @DisplayName("Đơn chưa đóng gói thì chưa phân công được")
    void orderNotPacked() {
        order.setStatus(OutboundStatus.PICKING);

        assertAppError(() -> shipments.create(assign(12, "VT260011"), principal(manager)),
                ErrorCode.INVALID_STATE, "Đơn phải được đóng gói trước khi phân công");
    }

    @Test
    @DisplayName("Mã vận đơn trùng bị từ chối")
    void duplicateTrackingNo() {
        when(repos.shipments.existsByTrackingNoIgnoreCase("VT260001")).thenReturn(true);

        assertAppError(() -> shipments.create(assign(12, "VT260001"), principal(manager)),
                ErrorCode.DUPLICATE, "Mã vận đơn đã được sử dụng");
        verify(repos.shipments, never()).save(any());
    }

    @Test
    @DisplayName("Chỉ chọn được tài khoản tài xế đang hoạt động")
    void notADriver() {
        assertFieldError(() -> shipments.create(assign(4, "VT260011"), principal(manager)), "driverUserId");
    }

    @Test
    @DisplayName("Đơn đang có chuyến hoạt động thì không phân công thêm")
    void activeShipmentExists() {
        when(repos.shipments.findFirstByOutboundOrderIdOrderByIdDesc(14L))
                .thenReturn(Optional.of(shipment(5, ShipmentStatus.ASSIGNED, "@user:tx_binh")));

        assertAppError(() -> shipments.create(assign(12, "VT260011"), principal(manager)),
                ErrorCode.INVALID_STATE, "Đơn đã có chuyến đang hoạt động");
    }

    @Test
    @DisplayName("Chuyến trước bị trễ thì được phân công lại")
    void reassignAfterLateShipment() {
        when(repos.shipments.findFirstByOutboundOrderIdOrderByIdDesc(14L))
                .thenReturn(Optional.of(shipment(4, ShipmentStatus.LATE, "@user:tx_binh")));

        assertThat(shipments.create(assign(12, "VT260012"), principal(manager)).status()).isEqualTo(ShipmentStatus.ASSIGNED);
    }

    @Test
    @DisplayName("Chỉ quản lý kho được phân công chuyến")
    void onlyManagerCanAssign() {
        assertFieldError(() -> shipments.create(assign(12, "VT260011"), principal(staff())), "role");
    }

    @Test
    @DisplayName("ĐVVC phải chọn trong danh sách; lưu tên hiển thị của ĐVVC")
    void carrierMustBeKnown() {
        assertFieldError(() -> shipments.create(new ShipmentRequest.Create(14L, "Vận tải lạ", null, null), principal(manager)),
                "carrierCode");
        ShipmentResponse created = shipments.create(new ShipmentRequest.Create(14L, "ghn", null, "X1"), principal(manager));
        assertThat(created.carrierName()).isEqualTo("Giao Hàng Nhanh");
    }

    @Test
    @DisplayName("Không chọn tài xế và bỏ trống mã vận đơn: tự sinh {ĐVVC}-{yyMMdd}-{STT}, bỏ qua số đã dùng")
    void assignWithoutDriverGeneratesTracking() {
        String today = ServiceFixtures.NOW.toLocalDate().format(java.time.format.DateTimeFormatter.ofPattern("yyMMdd"));
        when(repos.shipments.existsByTrackingNoIgnoreCase("GHN-" + today + "-0001")).thenReturn(true);

        ShipmentResponse created = shipments.create(new ShipmentRequest.Create(14L, "GHN", null, null), principal(manager));

        assertThat(created.trackingNo()).isEqualTo("GHN-" + today + "-0002");
        assertThat(created.driverName()).isNull();
        assertThat(shipments.suggestTracking("GHN").trackingNo()).isEqualTo("GHN-" + today + "-0002");
    }

    // ----- Báo giao thành công -----

    @Test
    @DisplayName("Tài xế báo đã giao chuyến của mình sau khi kho bàn giao; không báo lại lần hai")
    void driverReportsDelivered() {
        Shipment trip = shipment(11, ShipmentStatus.HANDED_OVER, "@user:tx_son");
        when(repos.shipments.findById(11L)).thenReturn(Optional.of(trip));

        shipments.markDelivered(11L, principal(driver));

        assertThat(trip.getDeliveredAt()).isEqualTo(ServiceFixtures.NOW);
        assertAppError(() -> shipments.markDelivered(11L, principal(driver)), ErrorCode.INVALID_STATE,
                "Chuyến đã được báo giao thành công");
    }

    @Test
    @DisplayName("Chưa bàn giao cho ĐVVC thì chưa báo giao được")
    void cannotReportBeforeHandover() {
        when(repos.shipments.findById(11L)).thenReturn(Optional.of(shipment(11, ShipmentStatus.ASSIGNED, "@user:tx_son")));

        assertAppError(() -> shipments.markDelivered(11L, principal(driver)), ErrorCode.INVALID_STATE,
                "Kho chưa bàn giao hàng cho đơn vị vận chuyển");
    }

    @Test
    @DisplayName("Kho chỉ ghi thay khi chuyến không có tài xế")
    void warehouseRecordsOnlyForExternalCarrier() {
        Shipment withDriver = shipment(11, ShipmentStatus.HANDED_OVER, "@user:tx_son");
        Shipment external = shipment(12, ShipmentStatus.HANDED_OVER, "@user:tx_son");
        external.setDriver(null);
        external.setDriverName(null);
        when(repos.shipments.findById(11L)).thenReturn(Optional.of(withDriver));
        when(repos.shipments.findById(12L)).thenReturn(Optional.of(external));

        assertAppError(() -> shipments.markDelivered(11L, principal(staff())), ErrorCode.INVALID_STATE,
                "Chuyến có tài xế phụ trách. Tài xế cần tự báo đã giao");
        shipments.markDelivered(12L, principal(staff()));
        assertThat(external.getDeliveredAt()).isNotNull();
    }

    // ----- Tài xế xem chuyến -----

    @Test
    @DisplayName("Tài xế chỉ thấy chuyến được giao cho mình")
    void driverSeesOnlyOwnShipments() {
        when(repos.shipments.findByDriverIdOrderByIdDesc(driver.getId()))
                .thenReturn(List.of(shipment(11, ShipmentStatus.ASSIGNED, "@user:tx_son")));

        List<ShipmentResponse> mine = shipments.listShipments(principal(driver));

        assertThat(mine).extracting(ShipmentResponse::id).containsExactly(11L);
        assertThat(mine.get(0).driverName()).isEqualTo("Nguyễn Hữu Sơn");
        verify(repos.shipments, never()).findAll(any(org.springframework.data.domain.Sort.class));
    }

    @Test
    @DisplayName("Tài xế mở chuyến của người khác thì báo không tìm thấy")
    void driverCannotOpenOthersShipment() {
        when(repos.shipments.findById(5L)).thenReturn(Optional.of(shipment(5, ShipmentStatus.ASSIGNED, "@user:tx_binh")));

        assertAppError(() -> shipments.getShipment(5L, principal(driver)), ErrorCode.NOT_FOUND, "Không tìm thấy chuyến");
    }

    // ----- Bàn giao hàng (OutboundOrderServiceImpl.handoverOrder) -----

    @Test
    @DisplayName("Bàn giao khi chưa phân công chuyến thì bị chặn")
    void handoverWithoutShipment() {
        ServiceFixtures.signIn(repos, staff());
        OutboundOrderServiceImpl orders = ServiceFixtures.outboundService(repos);

        assertAppError(() -> orders.handoverOrder(14L, new OutboundOrderRequest.Handover("Nguyễn Thị Mai")),
                ErrorCode.INVALID_STATE, "Cần phân công chuyến trước khi bàn giao");
    }

    @Test
    @DisplayName("Bàn giao: trừ tồn thực, trả số giữ, ghi sổ loại Xuất, chuyến và đơn chuyển Đã bàn giao")
    void handoverDispatchesStock() {
        ServiceFixtures.signIn(repos, staff());
        Inventory row = stock(1, batch(1, noodles(), "MI2509-A", LocalDate.of(2027, 4, 30), BatchStatus.OK),
                location(1, "A-01-01", "AMBIENT"), 500, 110);
        OutboundItem line = new OutboundItem();
        line.setId(30L);
        line.setProduct(row.getBatch().getProduct());
        line.setInventory(row);
        line.setQtyRequested(qty(50));
        line.setQtyReserved(qty(50));
        line.setQtyPicked(qty(50));
        Shipment trip = shipment(11, ShipmentStatus.ASSIGNED, "@user:tx_son");
        when(repos.outboundItems.findByOutboundOrderIdOrderById(14L)).thenReturn(List.of(line));
        when(repos.shipments.findFirstByOutboundOrderIdOrderByIdDesc(14L)).thenReturn(Optional.of(trip));
        when(repos.inventory.findByIdForUpdate(1L)).thenReturn(Optional.of(row));

        ServiceFixtures.outboundService(repos).handoverOrder(14L, new OutboundOrderRequest.Handover("Nguyễn Thị Mai"));

        assertThat(row.getQtyOnHand()).isEqualByComparingTo("450");
        assertThat(row.getQtyReserved()).isEqualByComparingTo("60");
        assertThat(trip.getStatus()).isEqualTo(ShipmentStatus.HANDED_OVER);
        assertThat(trip.getReceiverName()).isEqualTo("Nguyễn Thị Mai");
        assertThat(trip.getHandedBy().getUsername()).isEqualTo("nv_tuan");
        assertThat(order.getStatus()).isEqualTo(OutboundStatus.HANDED_OVER);
        verify(repos.movements).append(eq(1L), eq(1L), isNull(), eq(MovementType.OUT), eq("DX-TEST-14"),
                eq(qty(-50)), eq(4L), any(), isNull(), isNull());
    }
}
