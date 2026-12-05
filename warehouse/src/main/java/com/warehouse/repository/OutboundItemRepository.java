package com.warehouse.repository;

import com.warehouse.entity.OutboundItem;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface OutboundItemRepository extends JpaRepository<OutboundItem, Long> {
    List<OutboundItem> findByOutboundOrderIdOrderById(Long orderId);
}
