package com.warehouse.service.impl;

import com.warehouse.dto.request.OutboundOrderRequest;
import com.warehouse.dto.response.OutboundOrderResponse;
import com.warehouse.entity.*;
import com.warehouse.entity.enums.OutboundStatus;
import com.warehouse.entity.enums.Role;
import com.warehouse.entity.enums.Priority;
import com.warehouse.entity.enums.ShipmentStatus;
import com.warehouse.event.OutboundApprovedEvent;
import com.warehouse.exception.AppException;
import com.warehouse.exception.ErrorCode;
import com.warehouse.mapper.OutboundOrderMapper;
import com.warehouse.repository.*;
import com.warehouse.service.OutboundOrderService;
import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static com.warehouse.util.WarehouseRules.*;

@Service
@Transactional
@RequiredArgsConstructor
public class OutboundOrderServiceImpl implements OutboundOrderService {
    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private final OutboundOrderRepository orders;
    private final OutboundItemRepository items;
    private final ProductRepository products;
    private final ShipmentRepository shipments;
    private final AccountActor account;
    private final PickingPlanner planner;
    private final StockWriteLock lock;
    private final StockLedger ledger;
    private final ApplicationEventPublisher events;

    @Override
    @Transactional(readOnly = true)
    public List<OutboundOrderResponse> listOrders(OutboundOrderRequest.Search search, Principal principal) {
        User user = account.require(principal);
        boolean customer = user.getRole() == Role.CUSTOMER;
        require(search.from() == null || search.to() == null || !search.from().isAfter(search.to()),
                "from", "Ngày bắt đầu phải trước hoặc bằng ngày kết thúc");
        String pattern = likePattern(search.reference());
        var candidates = pattern != null ? orders.searchByOrderNo(pattern, customer ? user.getId() : null)
                : customer ? orders.findByCustomerId(user.getId()) : orders.findAll();
        Comparator<OutboundOrder> sort = customer
                ? Comparator.comparing(OutboundOrder::getCreatedAt).reversed().thenComparing(OutboundOrder::getOrderNo)
                : workQueue();
        return candidates.stream().filter(order -> matches(order, search)).sorted(sort)
                .map(order -> response(order, customer, false)).toList();
    }

    private Comparator<OutboundOrder> workQueue() {
        return Comparator.comparing((OutboundOrder order) -> order.getStatus() != OutboundStatus.NEW)
                .thenComparing(order -> order.getPriority() != Priority.EXPRESS)
                .thenComparing(OutboundOrder::getDeliveryDeadline, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(OutboundOrder::getCreatedAt)
                .thenComparing(OutboundOrder::getOrderNo);
    }

    private static boolean matches(OutboundOrder order, OutboundOrderRequest.Search search) {
        LocalDate date = order.getCreatedAt().toLocalDate();
        return (search.from() == null || !date.isBefore(search.from()))
                && (search.to() == null || !date.isAfter(search.to()))
                && (search.status() == null || order.getStatus() == search.status());
    }

    @Override
    public OutboundOrderResponse createOrder(OutboundOrderRequest.Create request, Principal principal) {
        lock.acquire();
        User customer = account.require(principal);
        require(request.deliveryDeadline() == null || request.deliveryDeadline().isAfter(ledger.now()),
                "deliveryDeadline", "Hạn giao đã qua");
        OutboundOrder order = new OutboundOrder();
        order.setCustomer(customer);
        order.setCreatedBy(customer);
        order.setCreatedAt(ledger.now());
        order.setOrderNo(documentNo("DX"));
        order.setShippingAddress(text(request.shippingAddress(), "shippingAddress"));
        order.setPriority(request.priority());
        order.setStatus(OutboundStatus.NEW);
        order.setDeliveryDeadline(request.deliveryDeadline());

        Map<Long, BigDecimal> demand = new LinkedHashMap<>();
        for (var line : request.items()) {
            BigDecimal quantity = positive(line.qtyRequested(), "qtyRequested");
            require(wholeQuantity(quantity), "qtyRequested", "Database hiện tại chỉ lưu số lượng nguyên INT");
            demand.merge(line.productId(), quantity, BigDecimal::add);
        }
        require(demand.values().stream().allMatch(OutboundOrderServiceImpl::wholeQuantity), "qtyRequested",
                "Tổng số lượng SKU vượt giới hạn INT");
        List<OutboundItem> lines = new ArrayList<>();
        demand.forEach((id, qty) -> {
            Product product = products.findById(id).filter(Product::isActive)
                    .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "SKU không tồn tại hoặc đã ngừng hoạt động"));
            lines.add(newItem(order, product, positive(qty, "qtyRequested")));
        });
        orders.save(order);
        items.saveAll(lines);
        return response(order, true, true);
    }

    @Override
    @Transactional(readOnly = true)
    public OutboundOrderResponse getOrder(Long id, Principal principal) {
        User user = account.require(principal);
        return response(visibleOrder(id, user), user.getRole() == Role.CUSTOMER, true);
    }

    @Override
    @Transactional(readOnly = true)
    public OutboundOrderResponse.Plan suggest(Long id) {
        OutboundOrder order = find(id);
        state(order.getStatus() == OutboundStatus.NEW, "Đơn không còn chờ duyệt");
        return planner.plan(lines(order)).response();
    }

    @Override
    public OutboundOrderResponse approveOrder(Long id) {
        lock.acquire();
        OutboundOrder order = findForUpdate(id);
        state(order.getStatus() == OutboundStatus.NEW, "Đơn không còn chờ duyệt");
        User manager = account.require();
        applyPlan(order, lines(order));
        order.setApprovedBy(manager);
        order.setStatus(OutboundStatus.APPROVED);
        events.publishEvent(new OutboundApprovedEvent(order.getId(), order.getOrderNo(), manager.getId()));
        return response(order, false, true);
    }

    @Override
    public OutboundOrderResponse reallocate(Long id, boolean returnedToStorage) {
        lock.acquire();
        OutboundOrder order = findForUpdate(id);
        state(order.getStatus() == OutboundStatus.APPROVED || order.getStatus() == OutboundStatus.PICKING,
                "Chỉ đổi lô trước khi đóng gói");
        List<OutboundItem> lines = lines(order);
        User user = account.require();
        state(returnedToStorage || lines.stream().noneMatch(line -> line.getQtyPicked().signum() > 0),
                "Cần xác nhận đã trả hàng vừa lấy về đúng ô trước khi đổi lô");
        Map<Long, OutboundItem> demands = new LinkedHashMap<>();
        for (OutboundItem line : lines) {
            if (line.getQtyReserved().signum() > 0) {
                ledger.release(ledger.rowForUpdate(line.getInventory().getId()), line.getQtyReserved(), order.getOrderNo(), user);
                line.setQtyReserved(ZERO);
            }
            OutboundItem first = demands.putIfAbsent(line.getProduct().getId(), line);
            if (first != null) {
                first.setQtyRequested(first.getQtyRequested().add(line.getQtyRequested()));
                items.delete(line);
            } else {
                line.setInventory(null);
                line.setQtyPicked(ZERO);
            }
        }
        applyPlan(order, List.copyOf(demands.values()));
        order.setStatus(OutboundStatus.APPROVED);
        return response(order, false, true);
    }

    private void applyPlan(OutboundOrder order, List<OutboundItem> demands) {
        // Tồn kho có thể đã thay đổi từ lúc xem gợi ý, nên cần tính lại khi khóa các dòng tồn.
        PickingPlanner.Plan plan = planner.planForUpdate(demands);
        if (!plan.shortages().isEmpty()) {
            String missing = plan.shortages().stream()
                    .map(row -> row.skuCode() + " thiếu " + row.missing().stripTrailingZeros().toPlainString())
                    .collect(Collectors.joining(", "));
            throw new AppException(ErrorCode.INSUFFICIENT_STOCK, missing);
        }
        Map<Long, List<PickingPlanner.Reservation>> byLine = plan.reservations().stream()
                .collect(Collectors.groupingBy(PickingPlanner.Reservation::itemId, LinkedHashMap::new, Collectors.toList()));
        User user = account.require();
        for (OutboundItem demand : demands) {
            boolean first = true;
            for (var reservation : byLine.get(demand.getId())) {
                Inventory row = ledger.rowForUpdate(reservation.row().getId());
                ledger.reserve(row, reservation.quantity(), order.getOrderNo(), user);
                // Mỗi dòng chỉ gắn với một lô tại một ô. Giữ ID dòng gốc cho phần phân bổ đầu tiên.
                OutboundItem line = first ? demand : newItem(order, demand.getProduct(), reservation.quantity());
                line.setStorageCondition(demand.getStorageCondition());
                line.setQtyRequested(reservation.quantity());
                line.setQtyReserved(reservation.quantity());
                line.setInventory(row);
                items.save(line);
                first = false;
            }
        }
    }

    @Override
    public OutboundOrderResponse pickOrder(Long id, OutboundOrderRequest.Pick request) {
        lock.acquire();
        OutboundOrder order = findForUpdate(id);
        state(order.getStatus() == OutboundStatus.APPROVED || order.getStatus() == OutboundStatus.PICKING,
                "Đơn phải được duyệt trước khi lấy hàng");
        List<OutboundItem> lines = lines(order);
        Map<Long, OutboundItem> byId = lines.stream().collect(Collectors.toMap(OutboundItem::getId, line -> line));
        for (var input : request.items()) {
            OutboundItem line = byId.get(input.outboundItemId());
            require(line != null, "outboundItemId", "Dòng lấy không thuộc đơn");
            Inventory row = line.getInventory();
            require(row != null && row.getId().equals(input.inventoryId())
                            && (input.batchId() == null || row.getBatch().getId().equals(input.batchId()))
                            && (input.locationId() == null || row.getLocation().getId().equals(input.locationId())),
                    "inventoryId", "Lô hoặc ô thực lấy không khớp dòng được phân bổ");
            checkEligible(row);
            BigDecimal amount = positive(input.qtyPicked(), "qtyPicked");
            require(wholeQuantity(amount), "qtyPicked", "Database hiện tại chỉ lưu số lượng nguyên INT");
            BigDecimal picked = line.getQtyPicked().add(amount);
            require(picked.compareTo(line.getQtyReserved()) <= 0, "qtyPicked",
                    "Vượt số đã giữ " + picked.subtract(line.getQtyReserved()).max(ZERO).stripTrailingZeros().toPlainString());
            line.setQtyPicked(picked);
        }
        if (order.getStatus() == OutboundStatus.APPROVED) {
            order.setStatus(OutboundStatus.PICKING);
        }
        return response(order, false, true);
    }

    private void checkEligible(Inventory row) {
        if (!ledger.eligible(row)) {
            var batch = row.getBatch();
            boolean expired = batch.getExpiryDate() != null && batch.getExpiryDate().isBefore(ledger.today());
            throw new AppException(ErrorCode.BATCH_NOT_ELIGIBLE, expired
                    ? "Lô " + batch.getBatchNo() + " đã hết hạn. Cần quản lý phân bổ lô khác"
                    : "Lô " + batch.getBatchNo() + " không còn đủ điều kiện. Cần quản lý kiểm tra");
        }
    }

    @Override
    public OutboundOrderResponse packOrder(Long id) {
        lock.acquire();
        OutboundOrder order = findForUpdate(id);
        state(order.getStatus() == OutboundStatus.PICKING
                        && lines(order).stream().allMatch(line -> line.getQtyPicked().compareTo(line.getQtyReserved()) == 0),
                "Cần lấy đủ số đã giữ trước khi đóng gói");
        lines(order).forEach(line -> checkEligible(line.getInventory()));
        order.setStatus(OutboundStatus.PACKED);
        return response(order, false, true);
    }

    @Override
    public OutboundOrderResponse handoverOrder(Long id, OutboundOrderRequest.Handover request) {
        lock.acquire();
        OutboundOrder order = findForUpdate(id);
        state(order.getStatus() == OutboundStatus.PACKED, "Đơn phải được đóng gói trước khi bàn giao");
        Shipment shipment = shipments.findFirstByOutboundOrderIdOrderByIdDesc(order.getId())
                .orElseThrow(() -> new AppException(ErrorCode.INVALID_STATE, "Cần phân công chuyến trước khi bàn giao"));
        state(shipment.getStatus() == ShipmentStatus.ASSIGNED, "Chuyến chưa được phân công hoặc đã bàn giao");
        User user = account.require();
        List<OutboundItem> lines = lines(order);
        for (OutboundItem line : lines) {
            state(line.getInventory() != null && line.getQtyPicked().compareTo(line.getQtyReserved()) == 0,
                    "Đơn chưa lấy đủ số đã giữ");
            Inventory row = ledger.rowForUpdate(line.getInventory().getId());
            checkEligible(row);
            ledger.dispatch(row, line.getQtyPicked(), order.getOrderNo(), user);
        }
        shipment.setReceiverName(text(request.receiverName(), "receiverName"));
        shipment.setHandedBy(user);
        shipment.setDispatchedAt(ledger.now());
        shipment.setStatus(ShipmentStatus.HANDED_OVER);
        order.setStatus(OutboundStatus.HANDED_OVER);
        return response(order, false, true);
    }

    @Override
    public OutboundOrderResponse cancelOrder(Long id, OutboundOrderRequest.Cancel request, Principal principal) {
        lock.acquire();
        User user = principal == null ? account.require() : account.require(principal);
        OutboundOrder order = findForUpdate(id);
        boolean customer = user.getRole() == Role.CUSTOMER;
        if (customer && !order.getCustomer().getId().equals(user.getId())) {
            // Dùng NOT_FOUND để không lộ đơn của khách khác.
            throw new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy đơn");
        }
        if (order.getStatus() == OutboundStatus.CANCELLED) {
            return response(order, customer, true);
        }
        state(order.getStatus() != OutboundStatus.HANDED_OVER, "Hàng đã bàn giao, không thể hủy đơn");
        state(!customer || order.getStatus() == OutboundStatus.NEW,
                "Đơn đã được kho duyệt, khách hàng không tự hủy được. Cần liên hệ quản lý kho");
        List<OutboundItem> lines = lines(order);
        String reason = text(request.reason(), "reason");
        for (OutboundItem line : lines) {
            if (line.getInventory() != null && line.getQtyReserved().signum() > 0) {
                ledger.release(ledger.rowForUpdate(line.getInventory().getId()), line.getQtyReserved(), order.getOrderNo(), user);
                line.setQtyReserved(ZERO);
            }
        }
        order.setStatus(OutboundStatus.CANCELLED);
        // cancel_reason là varchar(255); tiền tố giúp biết đơn do khách tự hủy.
        String stored = customer ? "Khách hủy: " + reason : reason;
        order.setCancelReason(stored.length() > 255 ? stored.substring(0, 255) : stored);
        return response(order, customer, true);
    }

    private OutboundOrder find(Long id) {
        return orders.findById(id).orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy đơn"));
    }

    private OutboundOrder findForUpdate(Long id) {
        return orders.findByIdForUpdate(id).orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy đơn"));
    }

    private OutboundOrder visibleOrder(Long id, User user) {
        OutboundOrder order = find(id);
        if (user.getRole() == Role.CUSTOMER && !order.getCustomer().getId().equals(user.getId())) {
            throw new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy đơn");
        }
        return order;
    }

    private List<OutboundItem> lines(OutboundOrder order) {
        return items.findByOutboundOrderIdOrderById(order.getId());
    }

    private OutboundOrderResponse response(OutboundOrder order, boolean customer, boolean detail) {
        Long shipmentId = detail && !customer ? shipments.findFirstByOutboundOrderIdOrderByIdDesc(order.getId())
                .map(Shipment::getId).orElse(null) : null;
        return OutboundOrderMapper.toResponse(order, lines(order), customer, shipmentId);
    }

    private static OutboundItem newItem(OutboundOrder order, Product product, BigDecimal quantity) {
        OutboundItem line = new OutboundItem();
        line.setOutboundOrder(order);
        line.setProduct(product);
        line.setQtyRequested(quantity);
        line.setQtyPicked(ZERO);
        line.setQtyReserved(ZERO);
        line.setStorageCondition(product.getStorageCondition());
        line.setUnitPrice(null);
        return line;
    }

    private static boolean wholeQuantity(BigDecimal value) {
        return value.stripTrailingZeros().scale() <= 0 && value.compareTo(BigDecimal.valueOf(Integer.MAX_VALUE)) <= 0;
    }
}
