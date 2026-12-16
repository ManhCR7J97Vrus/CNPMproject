package com.warehouse.service.impl;

import static com.warehouse.entity.enums.StocktakeStatus.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.warehouse.entity.Inventory;
import com.warehouse.entity.Location;
import com.warehouse.entity.Stocktake;
import com.warehouse.entity.enums.MovementType;
import com.warehouse.exception.AppException;
import com.warehouse.exception.ErrorCode;
import com.warehouse.repository.InventoryMovementRepository;
import com.warehouse.repository.InventoryRepository;
import com.warehouse.repository.LocationRepository;
import com.warehouse.repository.StocktakeRepository;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;

class StocktakeGuardTest {
    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final LocationRepository locations = mock(LocationRepository.class);
    private final StocktakeRepository sheets = mock(StocktakeRepository.class);
    private final StocktakeGuard guard = new StocktakeGuard(jdbc, locations, sheets);

    private void schema(boolean headers, boolean lines) throws SQLException {
        Connection connection = mock(Connection.class);
        DatabaseMetaData metadata = mock(DatabaseMetaData.class);
        when(connection.getMetaData()).thenReturn(metadata);
        when(connection.getCatalog()).thenReturn("test");
        for (String name : List.of("stocktakes", "stocktake_lines")) {
            ResultSet result = mock(ResultSet.class);
            when(result.next()).thenReturn(name.equals("stocktakes") ? headers : lines, false);
            when(result.getString("TABLE_NAME")).thenReturn(name);
            when(metadata.getTables(eq("test"), isNull(), eq(name), any())).thenReturn(result);
        }
        when(jdbc.execute(org.mockito.ArgumentMatchers.<ConnectionCallback<Boolean>>any()))
                .thenAnswer(call -> call.<ConnectionCallback<Boolean>>getArgument(0).doInConnection(connection));
    }

    @Test
    void originalDumpAllowsNormalWritesAndRejectsStocktake() throws SQLException {
        schema(false, false);
        guard.checkWrite(new Location());
        assertEquals(ErrorCode.NOT_IMPLEMENTED, assertThrows(AppException.class, guard::requireInstalled).getCode());
        verifyNoInteractions(locations, sheets);
    }

    @Test
    void partialSchemaBlocksWrites() throws SQLException {
        schema(true, false);
        assertThrows(AppException.class, () -> guard.checkWrite(new Location()));
    }

    @Test
    void openSheetBlocksSameLocationOnly() {
        Location first = new Location();
        Location second = new Location();
        when(locations.findLockedById(1L)).thenReturn(Optional.of(first));
        when(locations.findLockedById(2L)).thenReturn(Optional.of(second));
        when(sheets.findByLocationIdAndStatusIn(1L, List.of(COUNTING, SUBMITTED)))
                .thenReturn(Optional.of(new Stocktake()));
        assertThrows(AppException.class, () -> guard.lockFreeLocation(1L));
        assertSame(second, guard.lockFreeLocation(2L));
    }

    @Test
    void guardsEveryStockWriteBeforeChangingBalances() {
        StocktakeGuard blocked = mock(StocktakeGuard.class);
        var movements = mock(InventoryMovementRepository.class);
        StockLedger ledger = new StockLedger(mock(InventoryRepository.class), movements,
                mock(StorageRules.class), ServiceFixtures.clock(), blocked);
        Location source = new Location();
        source.setId(1L);
        Location destination = new Location();
        destination.setId(2L);
        Inventory row = new Inventory();
        row.setLocation(source);
        row.setQtyOnHand(BigDecimal.TEN);
        row.setQtyReserved(BigDecimal.ONE);
        doThrow(new AppException(ErrorCode.INVALID_STATE)).when(blocked).checkWrite(source);
        assertThrows(AppException.class, () -> ledger.reserve(row, BigDecimal.ONE, "A", null));
        assertThrows(AppException.class, () -> ledger.release(row, BigDecimal.ONE, "A", null));
        assertThrows(AppException.class, () -> ledger.dispatch(row, BigDecimal.ONE, "A", null));
        assertThrows(AppException.class, () -> ledger.putAway(null, source, false, BigDecimal.ONE,
                MovementType.IN, "A", null, null));
        assertThrows(AppException.class, () -> ledger.move(row, destination, BigDecimal.ONE, false, "A", null, null));
        row.setLocation(destination);
        assertThrows(AppException.class, () -> ledger.move(row, source, BigDecimal.ONE, false, "A", null, null));
        assertEquals(BigDecimal.TEN, row.getQtyOnHand());
        assertEquals(BigDecimal.ONE, row.getQtyReserved());
        verifyNoInteractions(movements);
    }
}
