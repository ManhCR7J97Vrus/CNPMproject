package com.warehouse.repository;

import com.warehouse.entity.Stocktake;
import com.warehouse.entity.enums.StocktakeStatus;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface StocktakeRepository extends JpaRepository<Stocktake, Long> {
    List<Stocktake> findAllByOrderByIdDesc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Stocktake> findLockedById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Stocktake> findByLocationIdAndStatusIn(Long locationId, Collection<StocktakeStatus> statuses);

    boolean existsByReferenceNo(String referenceNo);
}
