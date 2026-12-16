package com.warehouse.service.impl;

import com.warehouse.dto.request.ShipmentRequest;
import com.warehouse.dto.response.ShipmentResponse;
import com.warehouse.entity.OutboundOrder;
import com.warehouse.entity.Shipment;
import com.warehouse.entity.User;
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
    private final ShipmentRepository shipments;
    private final OutboundOrderRepository orders;
    private final UserRepository users;
    private final AccountActor account;
    private final StockWriteLock lock;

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
        // Dùng NOT_FOUND để tránh tiết lộ chuyến của tài xế khác qua ID.
        if (user.getRole() == Role.DRIVER && (shipment.getDriver() == null || !user.getId().equals(shipment.getDriver().getId()))) {
            throw new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy chuyến");
        }
        String displayName = displayDriverName(shipment);
        return ShipmentMapper.toResponse(shipment, displayName);
    }

    @Override
    public ShipmentResponse create(ShipmentRequest.Create request, Principal principal) {
        lock.acquire();
        User manager = account.require(principal);
        require(manager.getRole() == Role.MANAGER, "role", "Chỉ MANAGER được phân công chuyến");
        OutboundOrder order = orders.findByIdForUpdate(request.outboundOrderId())
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy đơn xuất"));
        state(order.getStatus() == OutboundStatus.PACKED, "Đơn phải được đóng gói trước khi phân công");
        User driver = users.findById(request.driverUserId())
                .filter(user -> user.isActive() && user.getRole() == Role.DRIVER)
                .orElseThrow(() -> new AppException(ErrorCode.VALIDATION_ERROR, "driverUserId",
                        "Tài khoản tài xế không tồn tại hoặc không hoạt động"));
        // Chỉ xét chuyến mới nhất vì chuyến bị từ chối trước đó có thể đã được thay thế.
        Shipment previous = shipments.findFirstByOutboundOrderIdOrderByIdDesc(order.getId()).orElse(null);
        state(previous == null || previous.getStatus() == ShipmentStatus.LATE || previous.getStatus() == ShipmentStatus.REFUSED,
                "Đơn đã có chuyến đang hoạt động");
        String tracking = optional(request.trackingNo());
        if (tracking != null && shipments.existsByTrackingNoIgnoreCase(tracking)) {
            throw new AppException(ErrorCode.DUPLICATE, "trackingNo", "Mã vận đơn đã được sử dụng");
        }
        Shipment shipment = new Shipment();
        shipment.setOutboundOrder(order);
        shipment.setCarrierName(text(request.carrierName(), "carrierName"));
        shipment.setDriver(driver);
        shipment.setDriverName(driver.getFullName());
        shipment.setDriverPhone(driver.getPhone());
        shipment.setTrackingNo(tracking);
        shipment.setStatus(ShipmentStatus.ASSIGNED);
        return ShipmentMapper.toResponse(shipments.save(shipment), driver.getFullName());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ShipmentResponse.Driver> drivers(Principal principal) {
        User user = account.require(principal);
        require(user.getRole() == Role.MANAGER, "role", "Chỉ MANAGER được xem danh sách tài xế");
        return users.findAllByRoleOrderByUsername(Role.DRIVER).stream()
                .filter(User::isActive).map(ShipmentMapper::driver).toList();
    }

    private Shipment find(Long id) {
        return shipments.findById(id).orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy chuyến"));
    }

    private static String displayDriverName(Shipment shipment) {
        return shipment.getDriver() == null ? shipment.getDriverName() : shipment.getDriver().getFullName();
    }
}
