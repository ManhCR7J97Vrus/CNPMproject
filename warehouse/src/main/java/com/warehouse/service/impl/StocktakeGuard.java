package com.warehouse.service.impl;

import static com.warehouse.entity.enums.StocktakeStatus.COUNTING;
import static com.warehouse.entity.enums.StocktakeStatus.SUBMITTED;
import static com.warehouse.util.WarehouseRules.state;

import com.warehouse.entity.Location;
import com.warehouse.exception.AppException;
import com.warehouse.exception.ErrorCode;
import com.warehouse.repository.LocationRepository;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import com.warehouse.repository.StocktakeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class StocktakeGuard {
    private final JdbcTemplate jdbc;
    private final LocationRepository locations;
    private final StocktakeRepository stocktakes;

    // The original MySQL dump has neither table. Check the current catalog
    // so ordinary stock writes keep working until the two tables are installed.
    boolean installed() {
        return Boolean.TRUE.equals(jdbc.execute((ConnectionCallback<Boolean>) connection -> {
            boolean headers = hasTable(connection, "stocktakes");
            boolean lines = hasTable(connection, "stocktake_lines");
            state(headers == lines, "Thiếu một trong hai bảng kiểm kê");
            return headers;
        }));
    }

    private boolean hasTable(Connection connection, String table) throws SQLException {
        try (var tables = connection.getMetaData().getTables(
                connection.getCatalog(), null, table, new String[]{"TABLE"})) {
            while (tables.next()) {
                if (table.equalsIgnoreCase(tables.getString("TABLE_NAME"))) {
                    return true;
                }
            }
            return false;
        }
    }

    void requireInstalled() {
        if (!installed()) {
            throw new AppException(ErrorCode.NOT_IMPLEMENTED, "Chưa có bảng kiểm kê");
        }
    }

    Location lockFreeLocation(Long id) {
        Location location = locations.findLockedById(id)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND));
        state(stocktakes.findByLocationIdAndStatusIn(id, List.of(COUNTING, SUBMITTED)).isEmpty(),
                "Ô đang kiểm kê");
        return location;
    }

    void checkWrite(Location location) {
        if (installed()) {
            lockFreeLocation(location.getId());
        }
    }
}
