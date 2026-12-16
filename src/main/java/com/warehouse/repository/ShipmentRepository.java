package com.warehouse.repository;

import com.warehouse.entity.Shipment;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ShipmentRepository extends JpaRepository<Shipment, Long> {
    Optional<Shipment> findFirstByOutboundOrderIdOrderByIdDesc(Long orderId);
    java.util.List<Shipment> findByDriverNameOrderByIdDesc(String driverName);
    boolean existsByTrackingNoIgnoreCase(String trackingNo);
}
