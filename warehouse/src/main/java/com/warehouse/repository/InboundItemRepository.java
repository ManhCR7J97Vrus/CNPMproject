package com.warehouse.repository;

import com.warehouse.entity.InboundItem;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface InboundItemRepository extends JpaRepository<InboundItem, Long> {
    List<InboundItem> findByInboundOrderIdOrderById(Long orderId);
    boolean existsByProposedBatchNoIgnoreCase(String proposedBatchNo);
    void deleteByInboundOrderId(Long orderId);
}
