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

    /** customerId null thì tìm mọi đơn. pattern lấy từ WarehouseRules.likePattern. */
    @Query("select o from OutboundOrder o where lower(o.orderNo) like :pattern escape '!'"
            + " and (:customerId is null or o.customer.id = :customerId)")
    List<OutboundOrder> searchByOrderNo(@Param("pattern") String pattern, @Param("customerId") Long customerId);
}
