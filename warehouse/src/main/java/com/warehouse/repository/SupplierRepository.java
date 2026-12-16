package com.warehouse.repository;

import com.warehouse.entity.Supplier;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface SupplierRepository extends JpaRepository<Supplier, Long> {
    boolean existsByLicenseNoIgnoreCaseAndIdNot(String licenseNo, Long id);

    @Query("""
                SELECT s FROM Supplier s
                WHERE LOWER(s.name) LIKE :pattern ESCAPE '!'
                   OR LOWER(s.phone) LIKE :pattern ESCAPE '!'
                ORDER BY s.name
            """)
    List<Supplier> search(@Param("pattern") String pattern);
}
