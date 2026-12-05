package com.warehouse.repository;

import com.warehouse.entity.OutboundOrder;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface OutboundOrderRepository extends JpaRepository<OutboundOrder, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from OutboundOrder o where o.id = :id")
    Optional<OutboundOrder> findByIdForUpdate(@Param("id") Long id);
    List<OutboundOrder> findByCustomerId(Long customerId);
    Optional<OutboundOrder> findByOrderNoIgnoreCase(String orderNo);
}
