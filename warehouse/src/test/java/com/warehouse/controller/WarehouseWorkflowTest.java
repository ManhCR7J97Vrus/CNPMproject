package com.warehouse.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletException;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.StreamSupport;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.util.TestPropertyValues;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

/**
 * Opt in with WAREHOUSE_MYSQL_TEST=true and DB_HOST, DB_PORT, DB_NAME, DB_USER, DB_PASSWORD
 * for a disposable MySQL 8.4 schema (e.g. warehouse_test) initialized from backupdata.sql.
 * Each run creates its own accounts and warehouse records. Discard the schema after use.
 */
@SpringBootTest(properties = {"warehouse.demo=false", "spring.flyway.enabled=false", "spring.jpa.hibernate.ddl-auto=none"})
@ActiveProfiles("dev")
@ContextConfiguration(initializers = WarehouseWorkflowTest.TestDatabase.class)
@AutoConfigureMockMvc
@Import(WarehouseWorkflowTest.TestTime.class)
@EnabledIfEnvironmentVariable(named = "WAREHOUSE_MYSQL_TEST", matches = "true")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class WarehouseWorkflowTest {
    private static final LocalDate DAY = LocalDate.of(2026, 11, 21);
    private static final LocalDateTime NOW = DAY.atTime(10, 0);
    private static final String IN = "/inbound-orders";
    private static final String OUT = "/outbound-orders";
    private static final String TRIPS = "/shipments";
    private static final String RUN = "it-" + UUID.randomUUID().toString().substring(0, 12);
    private static final String PASSWORD = UUID.randomUUID().toString();

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired AdjustableClock clock;

    private String admin, manager, staff, customer, customer2, driver;
    private long supplierId, staffId;

    static class TestDatabase implements ApplicationContextInitializer<ConfigurableApplicationContext> {
        @Override
        public void initialize(ConfigurableApplicationContext context) {
            // Check before AccountBootstrap can write anything. Never fall back to warehouse_db.
            String url = context.getEnvironment().getRequiredProperty("spring.datasource.url");
            if (!url.matches("jdbc:mysql://[^/?#]+/(?:[A-Za-z0-9_]+_test|(?:test|qa)_[A-Za-z0-9_]+)(?:[?].*)?")) {
                throw new IllegalStateException("Use a dedicated MySQL schema named *_test, test_* or qa_*");
            }
            TestPropertyValues.of("WAREHOUSE_ADMIN_USERNAME=" + RUN + "-admin",
                    "WAREHOUSE_ADMIN_PASSWORD=" + PASSWORD).applyTo(context);
        }
    }

    @BeforeAll
    void signIn() throws Exception {
        admin = login(RUN + "-admin", 200);
        user(RUN + "-manager", "MANAGER");
        staffId = user(RUN + "-staff", "STAFF");
        user(RUN + "-customer", "CUSTOMER");
        user(RUN + "-customer2", "CUSTOMER");
        user(RUN + "-driver", "DRIVER");
        manager = login(RUN + "-manager", 200);
        staff = login(RUN + "-staff", 200);
        customer = login(RUN + "-customer", 200);
        customer2 = login(RUN + "-customer2", 200);
        driver = login(RUN + "-driver", 200);

        JsonNode created = write("/suppliers", manager,
                Map.of("name", "Test Supplier", "licenseNo", RUN, "active", true), 200);
        supplierId = created.get("id").asLong();
        assertThat(supplierId).isPositive();
        assertThat(find(get("/suppliers", manager), "licenseNo", RUN).get("code").asText())
                .isEqualTo("SUP-" + supplierId);
    }

    @BeforeEach
    void resetTime() {
        clock.set(NOW);
    }

    @Test
    void lockedAccountsLoseAccessAndCustomersCannotManageInboundOrders() throws Exception {
        var example = fixture(false);
        String username = example.sku() + "-staff";
        long account = user(username, "STAFF");
        String token = login(username, 200);
        write("/users", admin, Map.of("username", username.toLowerCase(), "fullName", username,
                "password", PASSWORD, "role", "DRIVER"), 409);
        write("/users", manager, Map.of("username", username + "-other", "fullName", username,
                "password", PASSWORD, "role", "STAFF"), 403);
        put("/users/" + account, admin, Map.of("fullName", username, "role", "STAFF", "active", false), 200);
        login(username, 401);
        call(HttpMethod.GET, "/inventory", token, null, 401);
        call(HttpMethod.GET, "/inventory", customer, null, 403);

        call(HttpMethod.GET, "/suppliers", customer, null, 403);
        Map<String, Object> planned = Map.of("supplierId", supplierId,
                "items", List.of(Map.of("productId", example.product(), "qtyOrdered", 12)));
        write(IN, customer, planned, 403);
        JsonNode notice = write(IN, staff, planned, 200);
        String path = IN + "/" + notice.get("id").asLong();
        call(HttpMethod.GET, path, customer, null, 403);
        assertThat(get(path, manager).get("supplierId").asLong()).isEqualTo(supplierId);
        assertThat(get(path, staff).get("items").get(0).get("qtyOrdered").asInt()).isEqualTo(12);
    }

    @Test
    void catalogValidationAndInactiveSupplierPreserveExistingDocument() throws Exception {
        Fixture f = fixture(true);
        write("/products", manager, Map.of("skuCode", f.sku(), "name", "Duplicate", "category", "Food",
                "unit", "box", "active", true, "minStock", 0, "storageCondition", f.profile()), 409);
        long id = write("/suppliers", manager,
                Map.of("name", "Partner", "licenseNo", f.sku(), "active", true), 200).get("id").asLong();
        Map<String, Object> planned = Map.of("supplierId", id,
                "items", List.of(Map.of("productId", f.product(), "qtyOrdered", 5)));
        write(IN, staff, planned, 400);
        put("/products/" + f.product(), manager, productData(f.sku(), true, f.profile(), id), 200);
        JsonNode doc = write(IN, staff, planned, 200);
        put("/suppliers/" + id, manager, Map.of("name", "Partner", "active", false), 200);
        write(IN, staff, planned, 409);
        assertThat(get(IN + "/" + doc.path("id").asLong(), staff).path("supplierId").asLong()).isEqualTo(id);
    }

    @Test
    void confirmationPostsStockOnceAndRejectsReplay() throws Exception {
        Fixture f = fixture(true);
        receiveAndPost(f, f.a(), "A", 10, DAY.plusDays(5));
        JsonNode prepared = receive(f, List.of(new Receipt(f.a(), "A", 50, DAY.plusDays(5))));
        String path = IN + "/" + prepared.path("id").asLong();
        write(path + "/confirm", staff, null, 403);
        assertThat(stock(f, f.a()).path("qtyOnHand").asInt()).isEqualTo(10);
        assertThat(write(path + "/confirm", manager, null, 200).path("status").asText()).isEqualTo("CONFIRMED");
        assertThat(write(path + "/confirm", manager, null, 409).get("error").get("code").asText())
                .isEqualTo("ALREADY_CONFIRMED");
        assertThat(stock(f, f.a()).path("qtyOnHand").asInt()).isEqualTo(60);
        JsonNode ledger = get("/movements?referenceNo=" + prepared.path("orderNo").asText(), manager);
        assertThat(ledger.size()).isEqualTo(1);
        assertThat(ledger.get(0).path("changeQty").asInt()).isEqualTo(50);
    }

    @Test
    void laterLockedLocationStopsEveryInboundLine() throws Exception {
        Fixture f = fixture(false);
        receiveAndPost(f, f.a(), "A", 6, null);
        receiveAndPost(f, f.b(), "B", 8, null);
        JsonNode prepared = receive(f, List.of(new Receipt(f.a(), "A", 5, null), new Receipt(f.b(), "B", 3, null)));
        String path = IN + "/" + prepared.path("id").asLong();
        put("/locations/" + f.b(), manager, locationData(f.sku(), "B", true, f.profile()), 200);
        assertThat(write(path + "/confirm", manager, null, 422).get("error").get("code").asText())
                .isEqualTo("LOCATION_LOCKED");
        assertThat(stock(f, f.a()).path("qtyOnHand").asInt()).isEqualTo(6);
        assertThat(stock(f, f.b()).path("qtyOnHand").asInt()).isEqualTo(8);
        assertThat(get("/movements?referenceNo=" + prepared.path("orderNo").asText(), manager).size()).isZero();
        assertThat(get(path, staff).path("status").asText()).isEqualTo("RECEIVED");
    }

    @Test
    void fefoAndFifoRespectDateBoundsAndNeverReserveOnPreview() throws Exception {
        Fixture f = fixture(true);
        receiveAndPost(f, f.a(), "A", 8, DAY);
        receiveAndPost(f, f.a(), "B", 10, DAY.plusDays(7));
        // Receive X while valid, then advance past its expiry before requesting suggestions.
        clock.set(NOW.minusDays(2));
        receiveAndPost(f, f.a(), "X", 100, DAY.minusDays(1));
        clock.set(NOW);
        receiveAndPost(f, f.a(), "Y", 2, DAY.plusDays(8));
        receiveAndPost(f, f.b(), "Z", 10, DAY);
        put("/locations/" + f.b(), manager, locationData(f.sku(), "B", true, f.profile()), 200);
        JsonNode plan = get(OUT + "/" + newOrder(f, 15) + "/suggestions", staff).path("allocations");
        assertThat(names(plan, "batchNo")).containsExactly(f.sku() + "-A", f.sku() + "-B");
        assertThat(plan.get(0).path("qtyRequested").asInt()).isEqualTo(8);
        assertThat(plan.get(1).path("qtyRequested").asInt()).isEqualTo(7);
        assertThat(get("/inventory/summary?sku=" + f.sku(), staff).get("qtyReserved").asInt()).isZero();
        JsonNode alerts = get("/batches/alerts", manager);
        assertThat(namesForSku(alerts.path("expired"), f.sku())).containsExactly(f.sku() + "-X");
        assertThat(namesForSku(alerts.path("expiring"), f.sku()))
                .containsExactly(f.sku() + "-A", f.sku() + "-Z", f.sku() + "-B");
        call(HttpMethod.GET, "/batches/alerts", staff, null, 403);

        Fixture noExpiry = fixture(false);
        receiveAndPost(noExpiry, noExpiry.a(), "EARLY", 5, null);
        clock.set(NOW.plusMinutes(1));
        receiveAndPost(noExpiry, noExpiry.a(), "A-LATE", 5, null);
        assertThat(names(get(OUT + "/" + newOrder(noExpiry, 4) + "/suggestions", staff).path("allocations"), "batchNo"))
                .containsExactly(noExpiry.sku() + "-EARLY");
    }

    @Test
    void concurrentApprovalsCannotOverbookAndCancelReleasesOnlyItsReservation() throws Exception {
        Fixture f = fixture(false);
        receiveAndPost(f, f.a(), "A", 10, null);
        long a = newOrder(f, 8);
        long b = newOrder(f, 8);
        var first = CompletableFuture.supplyAsync(() -> approvalStatus(a));
        var second = CompletableFuture.supplyAsync(() -> approvalStatus(b));
        assertThat(List.of(first.join(), second.join())).containsExactlyInAnyOrder(200, 409);
        assertThat(stock(f, f.a()).get("qtyReserved").asInt()).isEqualTo(8);
        long winner = first.join() == 200 ? a : b;
        long loser = first.join() == 200 ? b : a;
        assertThat(get(OUT + "/" + loser, manager).path("status").asText()).isEqualTo("NEW");
<<<<<<< HEAD
        write(OUT + "/" + winner + "/cancel", customer, Map.of("reason", "Address changed"), 403);
=======
        // Khách chỉ tự hủy được đơn NEW; đơn đã duyệt bị chặn theo trạng thái.
        write(OUT + "/" + winner + "/cancel", customer, Map.of("reason", "Address changed"), 409);
>>>>>>> df12a9b (sua nghiep vu giao hang)
        assertThat(stock(f, f.a()).get("qtyReserved").asInt()).isEqualTo(8);
        JsonNode cancelled = write(OUT + "/" + winner + "/cancel", manager,
                Map.of("reason", "Approved cancellation"), 200);
        assertThat(cancelled.get("status").asText()).isEqualTo("CANCELLED");
        assertThat(stock(f, f.a()).get("qtyReserved").asInt()).isZero();
        assertThat(stock(f, f.a()).path("qtyOnHand").asInt()).isEqualTo(10);
    }

    @Test
    void pickPackAndHandoverDispatchStockOnlyOnce() throws Exception {
        Fixture f = fixture(false);
        receiveAndPost(f, f.a(), "A", 8, null);
        receiveAndPost(f, f.b(), "B", 10, null);
        long orderId = newOrder(f, 15);
        String order = OUT + "/" + orderId;
        JsonNode approved = write(order + "/approve", manager, null, 200);
        JsonNode a = approved.path("allocations").get(0);
        JsonNode b = approved.path("allocations").get(1);
        write(order + "/pick", staff, Map.of("items", List.of(pick(a, 1, f.b()))), 400);
        assertThat(write(order + "/pick", staff, Map.of("items", List.of(pick(a, 5, f.a()))), 200)
                .path("status").asText()).isEqualTo("PICKING");
        write(order + "/pack", staff, null, 409);
        write(order + "/pick", staff, Map.of("items", List.of(pick(a, 3, f.a()), pick(b, 7, f.b()))), 200);
        assertThat(write(order + "/pack", staff, null, 200).path("status").asText()).isEqualTo("PACKED");
        write(order + "/handover", staff, Map.of("receiverName", "Test"), 409);
        long driverId = user(f.sku() + "-assigned", "DRIVER");
        JsonNode assigned = write(TRIPS, manager, assignment(orderId, driverId, f.sku()), 200);
        String trip = TRIPS + "/" + assigned.get("id").asLong();
        call(HttpMethod.GET, trip, driver, null, 404);
        String assignedDriver = login(f.sku() + "-assigned", 200);
        assertThat(get(trip, assignedDriver).get("status").asText()).isEqualTo("ASSIGNED");
        assertThat(stock(f, f.a()).get("qtyReserved").asInt()).isEqualTo(8);
        write(order + "/handover", staff, Map.of("receiverName", ""), 400);
        Map<String, String> handover = Map.of("receiverName", "Test");
        assertThat(write(order + "/handover", staff, handover, 200).get("status").asText())
                .isEqualTo("HANDED_OVER");
        write(order + "/handover", staff, handover, 409);
        assertThat(get(trip, assignedDriver).get("status").asText()).isEqualTo("HANDED_OVER");
<<<<<<< HEAD
=======
        // Chuyến có tài xế: kho không ghi thay được, tài xế tự báo đã giao đúng một lần.
        write(trip + "/delivered", staff, null, 409);
        assertThat(write(trip + "/delivered", assignedDriver, null, 200).get("deliveredAt").isNull()).isFalse();
        write(trip + "/delivered", assignedDriver, null, 409);
>>>>>>> df12a9b (sua nghiep vu giao hang)
        assertThat(stock(f, f.a())).isNull();
        assertThat(stock(f, f.b()).get("qtyOnHand").asInt()).isEqualTo(3);
        assertThat(stock(f, f.b()).get("qtyReserved").asInt()).isZero();
        String movements = "/movements?type=OUT&referenceNo=" + approved.get("orderNo").asText();
        JsonNode ledger = get(movements, manager);
        assertThat(ledger.size()).isEqualTo(2);
        assertThat(ledger.get(0).get("changeQty").asInt() + ledger.get(1).get("changeQty").asInt()).isEqualTo(-15);
        write(order + "/cancel", manager, Map.of("reason", "After handover"), 409);
        assertThat(get(order, customer).has("allocations")).isFalse();
    }

    @Test
    void assignmentRejectsInvalidDriversDuplicateTripsAndTrackingNumbers() throws Exception {
        Fixture f = fixture(false);
        receiveAndPost(f, f.a(), "A", 12, null);
        long first = preparedOrder(f, 2);
        long second = preparedOrder(f, 2);
        long driverId = user(f.sku() + "-active", "DRIVER");
        var request = assignment(first, driverId, f.sku());
        write(TRIPS, staff, request, 403);
        write(TRIPS, manager, assignment(first, staffId, f.sku()), 400);
        JsonNode accepted = write(TRIPS, manager, request, 200);
        assertThat(accepted.get("status").asText()).isEqualTo("ASSIGNED");
        write(TRIPS, manager, assignment(first, driverId, f.sku() + "-other"), 409);
        JsonNode duplicate = write(TRIPS, manager, assignment(second, driverId, f.sku()), 409);
        assertThat(duplicate.get("error").get("code").asText()).isEqualTo("DUPLICATE");
        assertThat(get(OUT + "/" + second, manager).get("status").asText()).isEqualTo("PACKED");
        String trip = TRIPS + "/" + accepted.get("id").asLong();
        assertThat(get(trip, manager).get("outboundOrderId").asLong()).isEqualTo(first);
    }

    @Test
    void reportsIncludeWholeBusinessDayAndNetSameWarehouseTransferToZero() throws Exception {
        Fixture f = fixture(false);
        clock.set(DAY.minusDays(1).atTime(23, 59, 59));
        receiveAndPost(f, f.a(), "A", 20, null);
        clock.set(DAY.atStartOfDay());
        receiveAndPost(f, f.a(), "A", 2, null);
        long batch = stock(f, f.a()).path("batchId").asLong();
        transfer(batch, f.a(), f.b(), 4);
        clock.set(DAY.plusDays(1).atStartOfDay());
        receiveAndPost(f, f.a(), "A", 5, null);
        String query = "/reports/stock-summary?from=" + DAY + "&to=" + DAY + "&warehouseName=" + f.sku();
        JsonNode report = get(query, manager).get(0);
        assertThat(report.path("openingQty").asInt()).isEqualTo(20);
        assertThat(report.path("inboundQty").asInt()).isEqualTo(2);
        assertThat(report.path("netAdjustment").asInt()).isEqualTo(0);
        assertThat(report.path("closingQty").asInt()).isEqualTo(22);
        call(HttpMethod.GET, query, staff, null, 403);
        call(HttpMethod.GET, "/batches/" + batch + "/trace", staff, null, 403);
    }

    @Test
    void orderHistoryIsScopedToCustomer() throws Exception {
        Fixture f = fixture(false);
        long id = newOrder(f, 3);
        String order = OUT + "/" + id;
        call(HttpMethod.GET, order, customer2, null, 404);
        JsonNode available = get(OUT + "?from=" + DAY + "&to=" + DAY + "&status=NEW", customer);
        assertThat(names(available, "id")).contains(Long.toString(id));
        assertThat(names(get(OUT + "?from=" + DAY + "&to=" + DAY + "&status=NEW", customer2), "id"))
                .doesNotContain(Long.toString(id));
    }

    @Test
    void receivingValidatesPhysicalCountsExpiryAndLotBeforeConfirmation() throws Exception {
        Fixture f = fixture(true);
        JsonNode doc = write(IN, staff, Map.of("supplierId", supplierId,
                "items", List.of(Map.of("productId", f.product(), "qtyOrdered", 50, "unitCost", 12000))), 200);
        String path = IN + "/" + doc.path("id").asLong();
        Map<String, Object> counts = new HashMap<>(Map.of("inboundItemId", doc.path("items").get(0).path("id").asLong(),
                "qtyReceived", 48.5, "locationId", f.a(), "itemCondition", "DAMAGED",
                "batchNo", f.sku(), "expiryDate", DAY));
        write(path + "/receive", staff, Map.of("items", List.of(counts)), 400);
        counts.put("qtyReceived", 48);
        counts.remove("expiryDate");
        write(path + "/receive", staff, Map.of("items", List.of(counts)), 400);
        counts.put("expiryDate", DAY);
        counts.put("mfgDate", DAY.plusDays(1));
        write(path + "/receive", staff, Map.of("items", List.of(counts)), 400);
        counts.put("mfgDate", DAY.minusDays(8));
<<<<<<< HEAD
        counts.remove("batchNo");
        write(path + "/receive", staff, Map.of("items", List.of(counts)), 400);
        counts.put("batchNo", f.sku());
        var line = write(path + "/receive", staff, Map.of("items", List.of(counts)), 200).path("items").get(0);
=======
        // Thực nhận 48/50 mà không có lý do chênh lệch thì bị từ chối.
        write(path + "/receive", staff, Map.of("items", List.of(counts)), 400);
        counts.put("discrepancyReason", "NCC giao thiếu 2");
        counts.remove("batchNo");
        // Bỏ trống mã lô thì hệ thống tự sinh theo quy tắc {SKU}-{yyMMdd}-{STT}.
        var line = write(path + "/receive", staff, Map.of("items", List.of(counts)), 200).path("items").get(0);
        assertThat(line.get("batchNo").asText()).startsWith(f.sku() + "-");
>>>>>>> df12a9b (sua nghiep vu giao hang)
        assertThat(line.get("qtyRejected").asInt()).isEqualTo(48);
        assertThat(line.get("qtyMissing").asInt()).isEqualTo(2);
        assertThat(line.get("qtyAccepted").asInt()).isZero();
        assertThat(get(path, staff).path("status").asText()).isEqualTo("RECEIVED");
        assertThat(stock(f, f.a())).isNull();
    }

    @Test
    void pickedCancellationCannotConsumeReservedStock() throws Exception {
        Fixture f = fixture(false);
        receiveAndPost(f, f.a(), "A", 10, null);
        long orderId = preparedOrder(f, 8);

        String order = OUT + "/" + orderId;
        JsonNode packed = get(order, manager);
        JsonNode before = stock(f, f.a());
        assertThat(packed.get("status").asText()).isEqualTo("PACKED");
        assertThat(packed.get("items").get(0).get("qtyPicked").asInt()).isEqualTo(8);
        assertThat(before.get("qtyReserved").asInt()).isEqualTo(8);
        assertThat(before.get("qtyOnHand").asInt()).isEqualTo(10);
        String movements = "/movements?referenceNo=" + packed.get("orderNo").asText();
        JsonNode ledger = get(movements, manager);
        assertThat(names(ledger, "movementType")).containsExactly("RESERVE");

        // KT-23: the current MySQL constraint prevents releasing already picked stock.
        // This checks rollback, not a clean HTTP rejection. Tighten to the API error once implemented.
        assertThatThrownBy(() -> requestResult(HttpMethod.POST, order + "/cancel", manager,
                Map.of("reason", "Cancel before returning picked goods")))
                .isInstanceOf(ServletException.class)
                .rootCause().isInstanceOf(SQLException.class).hasMessageContaining("ck_outitem_qty");

        assertThat(get(order, manager)).isEqualTo(packed);
        assertThat(stock(f, f.a())).isEqualTo(before);
        assertThat(get(movements, manager)).isEqualTo(ledger);
    }

    private record Fixture(String sku, String profile, long product, long a, long b) {}
    private record Receipt(long location, String batch, int quantity, LocalDate expiry) {}

    private Fixture fixture(boolean dated) throws Exception {
        String sku = "IT-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase(java.util.Locale.ROOT);
        String profile = dated ? "COLD" : "AMBIENT";
        long product = write("/products", manager, productData(sku, dated, profile, supplierId), 200).get("id").asLong();
        long a = write("/locations", manager, locationData(sku, "A", false, profile), 200).get("id").asLong();
        long b = write("/locations", manager, locationData(sku, "B", false, profile), 200).get("id").asLong();
        return new Fixture(sku, profile, product, a, b);
    }

    private static Map<String, Object> productData(String sku, boolean dated, String profile, long supplier) {
        return Map.of("skuCode", sku, "name", sku, "category", "Samples", "unit", "box",
                "hasExpiry", dated, "expiryAlertDays", 7, "minStock", 0, "storageCondition", profile,
                "supplierIds", List.of(supplier), "active", true);
    }

    private static Map<String, Object> locationData(String warehouse, String code, boolean locked, String profile) {
        return Map.of("warehouseName", warehouse, "zoneName", "Zone", "code", warehouse + "-" + code,
                "storageCondition", profile, "active", true, "locked", locked);
    }

    private static Map<String, Object> assignment(long orderId, long driverId, String trackingNo) {
<<<<<<< HEAD
        return Map.of("outboundOrderId", orderId, "carrierName", "Carrier",
=======
        return Map.of("outboundOrderId", orderId, "carrierCode", "NOIBO",
>>>>>>> df12a9b (sua nghiep vu giao hang)
                "driverUserId", driverId, "trackingNo", trackingNo);
    }

    private String login(String username, int expected) throws Exception {
        JsonNode response = write("/auth/login", null, Map.of("username", username, "password", PASSWORD), expected);
        if (expected != 200) return null;
        assertThat(response.path("accessToken").asText()).isNotBlank();
        return response.get("accessToken").asText();
    }

    private long user(String username, String role) throws Exception {
        JsonNode created = write("/users", admin, Map.of("username", username, "fullName", username,
                "password", PASSWORD, "role", role), 200);
        assertThat(created.get("role").asText()).isEqualTo(role);
        return created.get("id").asLong();
    }

    private JsonNode receive(Fixture f, List<Receipt> receipts) throws Exception {
        var planned = receipts.stream().map(line -> Map.of("productId", f.product(),
                "qtyOrdered", line.quantity(), "unitCost", 1000)).toList();
        JsonNode draft = write(IN, staff, Map.of("supplierId", supplierId, "items", planned), 200);
        List<Map<String, Object>> received = new ArrayList<>();
        for (int i = 0; i < receipts.size(); i++) {
            Receipt line = receipts.get(i);
            Map<String, Object> body = new HashMap<>(Map.of("inboundItemId", draft.path("items").get(i).path("id").asLong(),
                    "locationId", line.location(), "qtyReceived", line.quantity(),
                    "batchNo", f.sku() + "-" + line.batch(), "itemCondition", "GOOD"));
            if (line.expiry() != null) {
                body.put("mfgDate", line.expiry().minusDays(14));
                body.put("expiryDate", line.expiry());
            }
            received.add(body);
        }
        return write(IN + "/" + draft.path("id").asLong() + "/receive", staff, Map.of("items", received), 200);
    }

    private void receiveAndPost(Fixture f, long location, String lot, int quantity, LocalDate expiry) throws Exception {
        confirmAndPost(receive(f, List.of(new Receipt(location, lot, quantity, expiry))));
    }

    private void confirmAndPost(JsonNode prepared) throws Exception {
        String path = IN + "/" + prepared.path("id").asLong();
        write(path + "/confirm", manager, null, 200);
    }

    private JsonNode stock(Fixture f, long location) throws Exception {
        return get("/inventory?sku=" + f.sku() + "&locationId=" + location, staff).get(0);
    }

    private long newOrder(Fixture f, int quantity) throws Exception {
        return write(OUT, customer, Map.of("shippingAddress", "Delivery point", "priority", "STANDARD",
                "items", List.of(Map.of("productId", f.product(), "qtyRequested", quantity))), 200).path("id").asLong();
    }

    private int approvalStatus(long id) {
        try {
            return requestResult(HttpMethod.POST, OUT + "/" + id + "/approve", manager, null).getResponse().getStatus();
        } catch (Exception error) {
            throw new IllegalStateException(error);
        }
    }

    private static Map<String, Object> pick(JsonNode line, int quantity, long location) {
        return Map.of("outboundItemId", line.path("itemId").asLong(), "inventoryId", line.path("inventoryId").asLong(),
                "batchId", line.path("batchId").asLong(), "locationId", location, "qtyPicked", quantity);
    }

    private long preparedOrder(Fixture f, int quantity) throws Exception {
        long id = newOrder(f, quantity);
        String path = OUT + "/" + id;
        JsonNode line = write(path + "/approve", manager, null, 200).path("allocations").get(0);
        write(path + "/pick", staff, Map.of("items", List.of(pick(line, quantity, f.a()))), 200);
        write(path + "/pack", staff, null, 200);
        assertThat(get(path, staff).path("status").asText()).isEqualTo("PACKED");
        return id;
    }

    private void transfer(long batch, long from, long to, int qty) throws Exception {
        write("/movements/transfer", staff, Map.of("batchId", batch,
                "fromLocationId", from, "toLocationId", to, "quantity", qty), 200);
    }

    private JsonNode get(String path, String token) throws Exception {
        return call(HttpMethod.GET, path, token, null, 200);
    }

    private JsonNode write(String path, String token, Object payload, int status) throws Exception {
        return call(HttpMethod.POST, path, token, payload, status);
    }

    private JsonNode put(String path, String token, Object payload, int status) throws Exception {
        return call(HttpMethod.PUT, path, token, payload, status);
    }

    private JsonNode call(HttpMethod method, String path, String token, Object payload, int expected) throws Exception {
        var response = requestResult(method, path, token, payload).getResponse();
        JsonNode tree = json.readTree(response.getContentAsByteArray());
        assertThat(response.getStatus()).as("%s %s (%s)", method, path, tree == null ? "" : tree.path("error"))
                .isEqualTo(expected);
        return tree;
    }

    private MvcResult requestResult(HttpMethod method, String path, String token, Object payload) throws Exception {
        var request = request(method, "/api/v1" + path).accept(MediaType.APPLICATION_JSON);
        if (token != null) request.header("Authorization", "Bearer " + token);
        if (payload != null) request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(payload));
        return mvc.perform(request).andReturn();
    }

    private static JsonNode find(JsonNode array, String field, String key) {
        return StreamSupport.stream(array.spliterator(), false).filter(row -> key.equals(row.path(field).asText()))
                .findFirst().orElseThrow();
    }

    private static List<String> names(JsonNode arr, String key) {
        return StreamSupport.stream(arr.spliterator(), false).map(row -> row.path(key).asText()).toList();
    }

    private static List<String> namesForSku(JsonNode arr, String sku) {
        return StreamSupport.stream(arr.spliterator(), false).filter(row -> sku.equals(row.path("skuCode").asText()))
                .map(row -> row.path("batchNo").asText()).toList();
    }

    @TestConfiguration
    static class TestTime {
        @Bean
        @Primary
        AdjustableClock adjustableClock() {
            return new AdjustableClock();
        }
    }

    static class AdjustableClock extends Clock {
        private final ZoneId zone = ZoneId.of("Asia/Ho_Chi_Minh");
        private volatile Instant instant = NOW.atZone(zone).toInstant();

        void set(LocalDateTime local) {
            instant = local.atZone(zone).toInstant();
        }

        @Override public ZoneId getZone() { return zone; }
        @Override public Clock withZone(ZoneId other) { return Clock.fixed(instant, other); }
        @Override public Instant instant() { return instant; }
    }
}
