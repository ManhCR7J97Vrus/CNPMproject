package com.warehouse.repository;

import com.warehouse.entity.Location;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.stereotype.Repository;

@Repository
public interface LocationRepository extends JpaRepository<Location, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Location> findLockedById(Long id);

    boolean existsByCodeIgnoreCaseAndIdNot(String code, Long id);
}
