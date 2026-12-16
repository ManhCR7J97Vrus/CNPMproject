package com.warehouse.service.impl;

import com.warehouse.dto.request.InboundOrderRequest;
import com.warehouse.dto.response.InboundOrderResponse;
import com.warehouse.entity.*;
import com.warehouse.entity.enums.*;
import com.warehouse.exception.AppException;
import com.warehouse.exception.ErrorCode;
import com.warehouse.mapper.InboundOrderMapper;
import com.warehouse.repository.*;
import com.warehouse.service.InboundOrderService;
import com.warehouse.util.BatchNoGenerator;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.warehouse.util.WarehouseRules.*;

@Service
@Transactional
@RequiredArgsConstructor
public class InboundOrderServiceImpl implements InboundOrderService {
    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private final InboundOrderRepository orders;
    private final InboundItemRepository items;
    private final SupplierRepository suppliers;
    private final ProductRepository products;
    private final BatchRepository batches;
    private final LocationRepository locations;
    private final StockWriteLock lock;
    private final AccountActor actor;
    private final StockLedger ledger;
    private final StorageRules storage;

    private record StorageZone(String warehouse, String zone) {
    }

    @Override
    @Transactional(readOnly = true)
    public List<InboundOrderResponse> listInboundOrders(String reference) {
        actor.require();
        String pattern = likePattern(reference);
        List<InboundOrder> rows = pattern == null
                ? orders.findAll(Sort.by(Sort.Direction.DESC, "createdAt", "id"))
                : orders.searchByOrderNo(pattern);
        return rows.stream().map(this::response).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public InboundOrderResponse getInbound(Long id) {
        actor.require();
        return response(find(id));
    }

    @Override
    public InboundOrderResponse createInbound(InboundOrderRequest.Write request) {
        lock.acquire();
        User user = actor.require();
        InboundOrder order = newOrder("PN", InboundStatus.DRAFT, user);
        return write(order, request);
    }

    @Override
    public InboundOrderResponse updateInbound(Long id, InboundOrderRequest.Write request) {
        lock.acquire();
        actor.require();
        InboundOrder order = findForUpdate(id);
        state(order.getStatus() == InboundStatus.DRAFT, "Chỉ sửa được phiếu nháp");
        return write(order, request);
    }

    private InboundOrderResponse write(InboundOrder order, InboundOrderRequest.Write request) {
        Long supplierId = request.supplierId();
        require(supplierId != null, "supplierId", "Cần chọn nhà cung cấp");
        Supplier supplier = suppliers.findById(supplierId).orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND));
        state(supplier.isActive(), "Nhà cung cấp đã ngừng hoạt động");
        require(request.expectedAt() == null || !request.expectedAt().toLocalDate().isBefore(ledger.today()),
                "expectedAt", "Ngày dự kiến nhận không được trước ngày hiện tại");
        order.setSupplier(supplier);
        order.setExpectedAt(request.expectedAt());
        boolean existing = order.getId() != null;
        orders.save(order);
        if (existing) {
            items.deleteByInboundOrderId(order.getId());
        }
        List<InboundItem> lines = request.items().stream().map(line -> {
            Product product = products.findById(line.productId()).filter(Product::isActive).orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "SKU không tồn tại hoặc đã ngừng hoạt động"));
            require(product.getSuppliers().stream().anyMatch(source -> source.getId().equals(supplierId)),
                    "productId", "SKU " + product.getSkuCode() + " không thuộc nhà cung cấp đã chọn");
            BigDecimal cost = line.unitCost() == null ? ZERO : amount(line.unitCost(), "unitCost");
            require(cost.scale() <= 2 && cost.precision() <= 15, "unitCost", "Đơn giá dùng tối đa 15 chữ số và 2 số lẻ");
            BigDecimal quantity = positive(line.qtyOrdered(), "qtyOrdered");
            require(wholeQuantity(quantity), "qtyOrdered", "Database hiện tại chỉ lưu số lượng nguyên INT");
            return newLine(order, product, quantity, cost);
        }).toList();
        return InboundOrderMapper.toResponse(order, items.saveAll(lines));
    }

    @Override
    public InboundOrderResponse receiveInbound(Long id, InboundOrderRequest.Receive request) {
        lock.acquire();
        actor.require();
        InboundOrder order = findForUpdate(id);
        state(order.getStatus() == InboundStatus.DRAFT || order.getStatus() == InboundStatus.RECEIVED, "Chỉ nhận hàng cho phiếu nháp hoặc phiếu đã nhận cần sửa kiểm đếm");
        Map<Long, InboundOrderRequest.ReceivedLine> submitted = new HashMap<>();
        for (var input : request.items()) {
            require(submitted.putIfAbsent(input.inboundItemId(), input) == null, "items", "Dòng nhận hàng bị lặp");
        }
        List<InboundItem> lines = lines(order);
        requireLineIds(submitted.keySet(), lines);
        Set<String> generated = new HashSet<>();
        for (InboundItem line : lines) {
            reconcile(line, submitted.get(line.getId()), generated);
        }
        order.setStatus(InboundStatus.RECEIVED);
        return InboundOrderMapper.toResponse(order, lines);
    }

    private void reconcile(InboundItem line, InboundOrderRequest.ReceivedLine input, Set<String> generated) {
        BigDecimal received = amount(input.qtyReceived(), "qtyReceived");
        ItemCondition condition = input.itemCondition() == null ? ItemCondition.GOOD : input.itemCondition();
        require(wholeQuantity(received), "qtyReceived", "Database hiện tại chỉ hỗ trợ số nguyên trong giới hạn INT");
        String batchNo = normalizeBatch(input.batchNo());
        if (received.signum() > 0) {
            checkDates(line.getProduct(), input.mfgDate(), input.expiryDate());
            checkAcceptedExpiry(condition, input.expiryDate());
            require(input.locationId() != null, "locationId", "Cần chọn ô cho hàng đã nhận");
            if (batchNo == null) {
                // Giữ mã đã sinh ở lần đối chiếu trước để không đổi mã khi chỉ sửa số đếm.
                batchNo = line.getProposedBatchNo() != null ? line.getProposedBatchNo()
                        : generateBatchNo(line.getProduct(), input.mfgDate(), generated);
            }
        }
        String reason = optional(input.discrepancyReason());
        require(!hasDiscrepancy(line.getQtyOrdered(), received) || reason != null, "discrepancyReason",
                "Số thực nhận của " + line.getProduct().getSkuCode() + " khác số đặt, cần nhập lý do chênh lệch");
        line.setQtyReceived(received);
        line.setItemCondition(condition);
        line.setProposedBatchNo(batchNo);
        line.setLocation(input.locationId() == null ? null : location(input.locationId()));
        line.setMfgDate(input.mfgDate());
        line.setExpiryDate(input.expiryDate());
        line.setNote(reason);
        if (input.unitCost() != null) {
            BigDecimal cost = amount(input.unitCost(), "unitCost");
            require(cost.scale() <= 2 && cost.precision() <= 15, "unitCost", "Đơn giá dùng tối đa 15 chữ số và 2 số lẻ");
            line.setUnitCost(cost);
        }
    }

    @Override
    public InboundOrderResponse confirmInbound(Long id, InboundOrderRequest.Placements request) {
        lock.acquire();
        User user = actor.require();
        InboundOrder order = findForUpdate(id);
        if (order.getStatus() == InboundStatus.CONFIRMED) {
            throw new AppException(ErrorCode.ALREADY_CONFIRMED, "Phiếu nhập đã được xác nhận");
        }
        state(order.getStatus() == InboundStatus.RECEIVED, "Cần nhận hàng trước khi xác nhận nhập kho");
        List<InboundItem> lines = lines(order);
        // Phiếu đã nhận trước khi có ràng buộc lý do vẫn phải bổ sung lý do trước khi duyệt.
        for (InboundItem line : lines) {
            state(!hasDiscrepancy(line.getQtyOrdered(), line.getQtyReceived()) || optional(line.getNote()) != null,
                    "Dòng " + line.getProduct().getSkuCode() + " có số thực nhận khác số đặt nhưng chưa có lý do. Cần đối chiếu lại trước khi duyệt");
        }
        List<InboundItem> received = lines.stream().filter(line -> line.getQtyReceived().signum() > 0).toList();
        Map<Long, InboundOrderRequest.Placement> placements = placements(request);
        if (request != null) {
            requireLineIds(placements.keySet(), received);
        }
        // Các lô cùng phiếu chưa được cộng vào tồn kho, nên phải nhóm riêng theo kho và khu để đối chiếu.
        Map<StorageZone, List<Batch>> planned = new HashMap<>();
        for (InboundItem line : received) {
            approveLine(order, line, placements.get(line.getId()), planned);
        }
        for (InboundItem line : received) {
            Batch batch = line.getBatch();
            ledger.putAway(batch, line.getLocation(), false, line.getQtyReceived(), MovementType.IN, order.getOrderNo(), user, line.getNote());
        }
        order.setConfirmedBy(user);
        order.setStatus(InboundStatus.CONFIRMED);
        return InboundOrderMapper.toResponse(order, lines);
    }

    private void approveLine(InboundOrder order, InboundItem line, InboundOrderRequest.Placement input, Map<StorageZone, List<Batch>> planned) {
        checkDates(line.getProduct(), line.getMfgDate(), line.getExpiryDate());
        checkAcceptedExpiry(line.getItemCondition(), line.getExpiryDate());
        if (input != null) {
            line.setLocation(location(input.locationId()));
            if (input.batchNo() != null) {
                line.setProposedBatchNo(normalizeBatch(input.batchNo()));
            }
        }
        require(line.getProposedBatchNo() != null, "batchNo", "Thiếu mã lô của " + line.getProduct().getSkuCode());
        require(line.getLocation() != null, "locationId", "Cần ô cho " + line.getProduct().getSkuCode());
        Batch batch = resolveBatch(order.getSupplier(), line);
        ledger.checkDestination(batch, line.getLocation(), false);
        Location location = line.getLocation();
        StorageZone zone = new StorageZone(location.getWarehouseName(), location.getZoneName());
        List<Batch> atZone = planned.computeIfAbsent(zone, ignored -> new ArrayList<>());
        state(atZone.stream().allMatch(other -> storage.compatible(batch.getProduct(), storage.condition(batch), other)), "Hai lô trong phiếu có điều kiện xung khắc trong khu " + location.getZoneName());
        atZone.add(batch);
        line.setBatch(batch);
    }

    private Batch resolveBatch(Supplier supplier, InboundItem line) {
        Product product = line.getProduct();
        String number = line.getProposedBatchNo();
        Batch existing = batches.findByProductIdAndBatchNoIgnoreCase(product.getId(), number).orElse(null);
        if (existing != null) {
            BatchStatus expectedStatus = line.getItemCondition() == ItemCondition.DAMAGED ? BatchStatus.DAMAGED : line.getItemCondition() == ItemCondition.SUSPECT ? BatchStatus.QUARANTINE : line.getExpiryDate() != null && line.getExpiryDate().isBefore(ledger.today()) ? BatchStatus.EXPIRED : BatchStatus.OK;
            boolean expiredButNotMarked = expectedStatus == BatchStatus.EXPIRED && existing.getStatus() == BatchStatus.OK;
            require((existing.getSupplier() == null || existing.getSupplier().getId().equals(supplier.getId())) && Objects.equals(existing.getMfgDate(), line.getMfgDate()) && Objects.equals(existing.getExpiryDate(), line.getExpiryDate()) && existing.getProduct().getId().equals(product.getId()) && (existing.getStatus() == expectedStatus || expiredButNotMarked), "batchNo", "Mã lô đã có với ngày, nguồn, SKU hoặc tình trạng khác");
            if (existing.getSupplier() == null) existing.setSupplier(supplier);
            return existing;
        }
        Batch batch = new Batch();
        batch.setProduct(product);
        batch.setSupplier(supplier);
        batch.setBatchNo(number);
        batch.setMfgDate(line.getMfgDate());
        batch.setExpiryDate(line.getExpiryDate());
        batch.setReceivedAt(ledger.now());
        batch.setStatus(line.getItemCondition() == ItemCondition.DAMAGED ? BatchStatus.DAMAGED : line.getItemCondition() == ItemCondition.SUSPECT ? BatchStatus.QUARANTINE : line.getExpiryDate() != null && line.getExpiryDate().isBefore(ledger.today()) ? BatchStatus.EXPIRED : BatchStatus.OK);
        return batches.save(batch);
    }

    private InboundOrder newOrder(String prefix, InboundStatus status, User user) {
        InboundOrder order = new InboundOrder();
        order.setOrderNo(documentNo(prefix));
        order.setCreatedBy(user);
        order.setCreatedAt(ledger.now());
        order.setStatus(status);
        return order;
    }

    private static InboundItem newLine(InboundOrder order, Product product, BigDecimal qty, BigDecimal cost) {
        InboundItem line = new InboundItem();
        line.setInboundOrder(order);
        line.setProduct(product);
        line.setQtyOrdered(qty);
        line.setQtyReceived(ZERO);
        line.setItemCondition(ItemCondition.GOOD);
        line.setUnitCost(cost);
        return line;
    }

    private static void checkDates(Product product, LocalDate mfg, LocalDate expiry) {
        require(!product.isHasExpiry() || expiry != null, "expiryDate", "Cần hạn dùng của " + product.getSkuCode());
        require(mfg == null || expiry == null || !expiry.isBefore(mfg), "expiryDate", "Hạn dùng phải từ ngày sản xuất trở đi");
    }

    private void checkAcceptedExpiry(ItemCondition condition, LocalDate expiry) {
        require(condition != ItemCondition.GOOD || expiry == null || !expiry.isBefore(ledger.today()),
                "expiryDate", "Hàng đã hết hạn không được ghi nhận Đạt. Cần phân loại lại tình trạng hàng");
    }

    private String generateBatchNo(Product product, LocalDate mfgDate, Set<String> generated) {
        String prefix = BatchNoGenerator.prefix(product.getSkuCode(), mfgDate, ledger.today());
        String number = BatchNoGenerator.next(prefix, candidate -> generated.contains(candidate)
                || batches.existsByBatchNoIgnoreCase(candidate)
                || items.existsByProposedBatchNoIgnoreCase(candidate));
        generated.add(number);
        return number;
    }

    private static String normalizeBatch(String batch) {
        if (optional(batch) == null) return null;
        String normalized = code(batch, "batchNo");
        require(normalized.length() <= 40, "batchNo", "Mã lô dài tối đa 40 ký tự");
        return normalized;
    }

    private static boolean hasDiscrepancy(BigDecimal ordered, BigDecimal received) {
        BigDecimal actual = received == null ? ZERO : received;
        return ordered != null && ordered.compareTo(actual) != 0;
    }

    private static boolean wholeQuantity(BigDecimal value) {
        return value.stripTrailingZeros().scale() <= 0 && value.compareTo(BigDecimal.valueOf(Integer.MAX_VALUE)) <= 0;
    }

    private static Map<Long, InboundOrderRequest.Placement> placements(InboundOrderRequest.Placements request) {
        Map<Long, InboundOrderRequest.Placement> result = new HashMap<>();
        if (request != null) {
            for (var item : request.items()) {
                require(result.putIfAbsent(item.inboundItemId(), item) == null, "items", "Dòng đối chiếu bị lặp");
            }
        }
        return result;
    }

    private static void requireLineIds(Set<Long> ids, List<InboundItem> lines) {
        require(ids.size() == lines.size() && lines.stream().allMatch(line -> ids.contains(line.getId())), "items", "Cần đối chiếu đủ từng dòng của phiếu");
    }

    private Location location(Long id) {
        return locations.findById(id).orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy ô kho"));
    }

    private InboundOrder find(Long id) {
        return orders.findById(id).orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy phiếu nhập"));
    }

    private InboundOrder findForUpdate(Long id) {
        return orders.findByIdForUpdate(id).orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy phiếu nhập"));
    }

    private List<InboundItem> lines(InboundOrder order) {
        return items.findByInboundOrderIdOrderById(order.getId());
    }

    private static List<InboundItem> accepted(List<InboundItem> lines) {
        return lines.stream().filter(line -> line.getQtyReceived() != null && line.getQtyReceived().signum() > 0).toList();
    }

    private InboundOrderResponse response(InboundOrder order) {
        return InboundOrderMapper.toResponse(order, lines(order));
    }
}
