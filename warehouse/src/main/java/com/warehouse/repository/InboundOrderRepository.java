package com.warehouse.repository;

import com.warehouse.entity.InboundOrder;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface InboundOrderRepository extends JpaRepository<InboundOrder, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from InboundOrder o where o.id = :id")
    Optional<InboundOrder> findByIdForUpdate(@Param("id") Long id);
    Optional<InboundOrder> findByOrderNoIgnoreCase(String orderNo);
}
