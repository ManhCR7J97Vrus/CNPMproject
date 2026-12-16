package com.warehouse.repository;

import com.warehouse.entity.Inventory;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;


@Repository
public interface InventoryRepository extends JpaRepository<Inventory, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<Inventory> findByLocationIdOrderById(Long locationId);

    boolean existsByLocationId(Long locationId);
    List<Inventory> findByQtyOnHandGreaterThan(BigDecimal quantity);
    List<Inventory> findByLocationIdInOrderById(java.util.Collection<Long> locationIds);
    Optional<Inventory> findByBatchIdAndLocationId(Long batchId, Long locationId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Inventory i where i.batch.id = :batchId and i.location.id = :locationId")
    Optional<Inventory> findByBatchIdAndLocationIdForUpdate(@Param("batchId") Long batchId,
                                                              @Param("locationId") Long locationId);
    List<Inventory> findByBatchProductIdAndQtyOnHandGreaterThan(Long productId, BigDecimal threshold);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Inventory i join i.batch b where b.product.id = :productId and i.qtyOnHand > :threshold order by i.id")
    List<Inventory> findByBatchProductIdAndQtyOnHandGreaterThanForUpdate(@Param("productId") Long productId,
                                                                          @Param("threshold") BigDecimal threshold);
    List<Inventory> findByLocationWarehouseNameAndLocationZoneNameAndQtyOnHandGreaterThan(
            String warehouseName, String zoneName, BigDecimal threshold);

    /** Khóa dòng tồn trong transaction duyệt đơn và giữ chỗ. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Inventory i where i.id = :id")
    Optional<Inventory> findByIdForUpdate(@Param("id") Long id);

    /** Tham số null thì bỏ qua điều kiện đó. Các pattern lấy từ WarehouseRules.likePattern. */
    @Query("select i from Inventory i join i.batch b join b.product p join i.location l where i.qtyOnHand > 0"
            + " and (:sku is null or lower(p.skuCode) like :sku escape '!')"
            + " and (:batchNo is null or lower(b.batchNo) like :batchNo escape '!')"
            + " and (:locationCode is null or lower(l.code) like :locationCode escape '!')"
            + " and (:warehouseName is null or lower(l.warehouseName) like :warehouseName escape '!')")
    List<Inventory> searchText(@Param("sku") String sku, @Param("batchNo") String batchNo,
                               @Param("locationCode") String locationCode, @Param("warehouseName") String warehouseName);
}
