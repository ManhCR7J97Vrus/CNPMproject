package com.warehouse.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.util.concurrent.locks.ReentrantLock;

/** Serializes writes with the lock table, or in-process when the local dump lacks that table. */
@Component
@RequiredArgsConstructor
class StockWriteLock {
    private final JdbcTemplate jdbc;
    private final ReentrantLock localLock = new ReentrantLock(true);

    @Value("${warehouse.write-lock.local:false}")
    private boolean localMode;

    @Transactional(propagation = Propagation.MANDATORY)
    public void acquire() {
        if (localMode) {
            localLock.lock();
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    localLock.unlock();
                }
            });
            return;
        }
        jdbc.queryForObject("SELECT lock_id FROM stock_write_lock WHERE lock_id = 1 FOR UPDATE", Integer.class);
    }
}
