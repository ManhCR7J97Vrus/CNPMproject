package com.warehouse.service.impl;

import com.warehouse.dto.request.ShipmentRequest;
import com.warehouse.dto.response.ShipmentResponse;
import com.warehouse.entity.OutboundOrder;
import com.warehouse.entity.Shipment;
import com.warehouse.entity.User;
import com.warehouse.entity.enums.Carrier;
import com.warehouse.entity.enums.OutboundStatus;
import com.warehouse.entity.enums.Role;
import com.warehouse.entity.enums.ShipmentStatus;
import com.warehouse.exception.AppException;
import com.warehouse.exception.ErrorCode;
import com.warehouse.mapper.ShipmentMapper;
import com.warehouse.repository.OutboundOrderRepository;
import com.warehouse.repository.ShipmentRepository;
import com.warehouse.repository.UserRepository;
import com.warehouse.service.ShipmentService;
import java.security.Principal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static com.warehouse.util.WarehouseRules.*;

@Service
@Transactional
@RequiredArgsConstructor
public class ShipmentServiceImpl implements ShipmentService {
<<<<<<< HEAD
=======
    private static final DateTimeFormatter TRACKING_DATE = DateTimeFormatter.ofPattern("yyMMdd");
    private static final int MAX_TRACKING_SEQUENCE = 9999;

>>>>>>> df12a9b (sua nghiep vu giao hang)
    private final ShipmentRepository shipments;
    private final OutboundOrderRepository orders;
    private final UserRepository users;
    private final AccountActor account;
    private final StockWriteLock lock;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public List<ShipmentResponse> listShipments(Principal principal) {
        User user = account.require(principal);
        if (user.getRole() == Role.DRIVER) {
            return shipments.findByDriverIdOrderByIdDesc(user.getId()).stream()
                    .map(row -> ShipmentMapper.toResponse(row, user.getFullName())).toList();
        }
        return shipments.findAll(Sort.by(Sort.Direction.DESC, "id")).stream().map(row ->
                ShipmentMapper.toResponse(row, displayDriverName(row))).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ShipmentResponse getShipment(Long id, Principal principal) {
        User user = account.require(principal);
        Shipment shipment = find(id);
<<<<<<< HEAD
        // Dùng NOT_FOUND để tránh tiết lộ chuyến của tài xế khác qua ID.
        if (user.getRole() == Role.DRIVER && (shipment.getDriver() == null || !user.getId().equals(shipment.getDriver().getId()))) {
            throw new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy chuyến");
        }
=======
        requireVisible(user, shipment);
>>>>>>> df12a9b (sua nghiep vu giao hang)
        String displayName = displayDriverName(shipment);
        return ShipmentMapper.toResponse(shipment, displayName);
    }

    @Override
    public ShipmentResponse create(ShipmentRequest.Create request, Principal principal) {
        lock.acquire();
        User manager = account.require(principal);
        require(manager.getRole() == Role.MANAGER, "role", "Chỉ MANAGER được phân công chuyến");
        Carrier carrier = carrier(request.carrierCode());
        OutboundOrder order = orders.findByIdForUpdate(request.outboundOrderId())
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy đơn xuất"));
        state(order.getStatus() == OutboundStatus.PACKED, "Đơn phải được đóng gói trước khi phân công");
        // Tài xế không bắt buộc. Nếu có chọn thì phải là tài khoản DRIVER đang hoạt động.
        User driver = request.driverUserId() == null ? null : users.findById(request.driverUserId())
                .filter(user -> user.isActive() && user.getRole() == Role.DRIVER)
                .orElseThrow(() -> new AppException(ErrorCode.VALIDATION_ERROR, "driverUserId",
                        "Tài khoản tài xế không tồn tại hoặc không hoạt động"));
        // Chỉ xét chuyến mới nhất vì chuyến bị từ chối trước đó có thể đã được thay thế.
        Shipment previous = shipments.findFirstByOutboundOrderIdOrderByIdDesc(order.getId()).orElse(null);
        state(previous == null || previous.getStatus() == ShipmentStatus.LATE || previous.getStatus() == ShipmentStatus.REFUSED,
                "Đơn đã có chuyến đang hoạt động");
        String tracking = optional(request.trackingNo());
        if (tracking == null) {
            tracking = nextTrackingNo(carrier);
        } else if (shipments.existsByTrackingNoIgnoreCase(tracking)) {
            throw new AppException(ErrorCode.DUPLICATE, "trackingNo", "Mã vận đơn đã được sử dụng");
        }
        Shipment shipment = new Shipment();
        shipment.setOutboundOrder(order);
<<<<<<< HEAD
        shipment.setCarrierName(text(request.carrierName(), "carrierName"));
        shipment.setDriver(driver);
        shipment.setDriverName(driver.getFullName());
        shipment.setDriverPhone(driver.getPhone());
        shipment.setTrackingNo(tracking);
        shipment.setStatus(ShipmentStatus.ASSIGNED);
        return ShipmentMapper.toResponse(shipments.save(shipment), driver.getFullName());
=======
        shipment.setCarrierName(carrier.displayName());
        shipment.setDriver(driver);
        shipment.setDriverName(driver == null ? null : driver.getFullName());
        shipment.setDriverPhone(driver == null ? null : driver.getPhone());
        shipment.setTrackingNo(tracking);
        shipment.setStatus(ShipmentStatus.ASSIGNED);
        return ShipmentMapper.toResponse(shipments.save(shipment), driver == null ? null : driver.getFullName());
>>>>>>> df12a9b (sua nghiep vu giao hang)
    }

    @Override
    @Transactional(readOnly = true)
    public List<ShipmentResponse.Driver> drivers(Principal principal) {
        User user = account.require(principal);
        require(user.getRole() == Role.MANAGER, "role", "Chỉ MANAGER được xem danh sách tài xế");
        return users.findAllByRoleOrderByUsername(Role.DRIVER).stream()
                .filter(User::isActive).map(ShipmentMapper::driver).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ShipmentResponse.CarrierOption> carriers() {
        return Arrays.stream(Carrier.values())
                .map(carrier -> new ShipmentResponse.CarrierOption(carrier.name(), carrier.displayName())).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ShipmentResponse.TrackingSuggestion suggestTracking(String carrierCode) {
        Carrier carrier = carrier(carrierCode);
        // Chỉ là gợi ý. Mã chính thức được kiểm tra lại khi tạo chuyến dưới khóa ghi.
        return new ShipmentResponse.TrackingSuggestion(carrier.name(), nextTrackingNo(carrier));
    }

    @Override
    public ShipmentResponse markDelivered(Long id, Principal principal) {
        lock.acquire();
        User user = account.require(principal);
        Shipment shipment = find(id);
        requireVisible(user, shipment);
        if (user.getRole() != Role.DRIVER) {
            // Kho chỉ ghi thay khi chuyến không gắn tài khoản tài xế, ví dụ giao qua đơn vị bên ngoài.
            state(shipment.getDriver() == null, "Chuyến có tài xế phụ trách. Tài xế cần tự báo đã giao");
        }
        state(shipment.getStatus() == ShipmentStatus.HANDED_OVER, "Kho chưa bàn giao hàng cho đơn vị vận chuyển");
        state(shipment.getDeliveredAt() == null, "Chuyến đã được báo giao thành công");
        shipment.setDeliveredAt(LocalDateTime.now(clock));
        return ShipmentMapper.toResponse(shipment, displayDriverName(shipment));
    }

    private String nextTrackingNo(Carrier carrier) {
        String prefix = carrier.name() + "-" + LocalDate.now(clock).format(TRACKING_DATE) + "-";
        for (int sequence = 1; sequence <= MAX_TRACKING_SEQUENCE; sequence++) {
            String candidate = prefix + String.format("%04d", sequence);
            if (!shipments.existsByTrackingNoIgnoreCase(candidate)) {
                return candidate;
            }
        }
        throw new AppException(ErrorCode.INVALID_STATE, "Đã dùng hết số vận đơn trong ngày cho " + carrier.name()
                + ". Cần nhập mã vận đơn thủ công");
    }

    private static Carrier carrier(String code) {
        return Carrier.fromCode(code).orElseThrow(() -> new AppException(ErrorCode.VALIDATION_ERROR, "carrierCode",
                "Cần chọn đơn vị vận chuyển trong danh sách"));
    }

    private static void requireVisible(User user, Shipment shipment) {
        // Dùng NOT_FOUND để tránh tiết lộ chuyến của tài xế khác qua ID.
        if (user.getRole() == Role.DRIVER && (shipment.getDriver() == null || !user.getId().equals(shipment.getDriver().getId()))) {
            throw new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy chuyến");
        }
    }

    private Shipment find(Long id) {
        return shipments.findById(id).orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy chuyến"));
    }

    private static String displayDriverName(Shipment shipment) {
        return shipment.getDriver() == null ? shipment.getDriverName() : shipment.getDriver().getFullName();
    }
}
