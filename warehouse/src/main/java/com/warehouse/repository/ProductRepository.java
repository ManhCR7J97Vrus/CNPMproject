package com.warehouse.repository;

import com.warehouse.entity.Product;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {
    boolean existsBySkuCodeIgnoreCaseAndIdNot(String skuCode, Long id);

    /** Tìm theo SKU, tên hoặc nhóm hàng. pattern lấy từ WarehouseRules.likePattern. */
    @Query("select p from Product p where lower(p.skuCode) like :pattern escape '!'"
            + " or lower(p.name) like :pattern escape '!' or lower(p.category) like :pattern escape '!'"
            + " order by p.skuCode")
    List<Product> search(@Param("pattern") String pattern);
}
