package com.warehouse.service.impl;

import static com.warehouse.entity.enums.StocktakeStatus.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.warehouse.dto.request.StocktakeRequest.Count;
import com.warehouse.dto.request.StocktakeRequest.Item;
import com.warehouse.entity.*;
import com.warehouse.entity.enums.MovementType;
import com.warehouse.entity.enums.Role;
import com.warehouse.exception.AppException;
import com.warehouse.exception.ErrorCode;
import com.warehouse.repository.InventoryMovementRepository;
import com.warehouse.repository.InventoryRepository;
import com.warehouse.repository.StocktakeRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class StocktakeServiceTest {
    private final StocktakeRepository sheets = mock(StocktakeRepository.class);
    private final InventoryRepository inventory = mock(InventoryRepository.class);
    private final InventoryMovementRepository movements = mock(InventoryMovementRepository.class);
    private final StocktakeGuard guard = mock(StocktakeGuard.class);
    private final AccountActor actor = mock(AccountActor.class);
    private final StockLedger ledger = new StockLedger(inventory, movements, mock(StorageRules.class),
            ServiceFixtures.clock(), guard);
    private final StocktakeServiceImpl service = new StocktakeServiceImpl(sheets, inventory, movements,
            guard, mock(StockWriteLock.class), ledger, actor);
    private final Location location = new Location();
    private final User user = new User();
    private final Stocktake sheet = new Stocktake();
    private Inventory row;

    private Inventory balance(long id, int qty) {
        Batch batch = new Batch();
        batch.setProduct(new Product());
        batch.setId(id);
        Inventory stock = new Inventory();
        stock.setBatch(batch);
        stock.setLocation(location);
        stock.setQtyOnHand(BigDecimal.valueOf(qty));
        stock.setQtyReserved(BigDecimal.ZERO);
        return stock;
    }

    @BeforeEach
    void setUp() {
        user.setRole(Role.MANAGER);
        user.setId(7L);
        user.setUsername("manager");
        when(actor.require()).thenReturn(user);
        location.setId(1L);
        location.setActive(true);
        row = balance(9, 10);
        when(guard.lockFreeLocation(1L)).thenReturn(location);
        when(inventory.findByLocationIdOrderById(1L)).thenReturn(List.of(row));
        sheet.setLocation(location);
        sheet.setReferenceNo("KK-41");
        sheet.setStatus(COUNTING);
        sheet.snapshot(row);
        sheet.getLines().get(0).setId(17L);
        when(sheets.findLockedById(41L)).thenReturn(Optional.of(sheet));
        when(sheets.findById(41L)).thenReturn(Optional.of(sheet));
    }

    private Count count(String qty, String reason) {
        return new Count(List.of(new Item(17L, new BigDecimal(qty), reason)));
    }

    @Test
    void createCapturesSnapshotAndDoesNotCountZeroByDefault() {
        when(sheets.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));
        row.setQtyReserved(BigDecimal.valueOf(2));
        var created = service.createStocktake(1L);
        assertEquals(COUNTING, created.status());
        assertEquals("manager", created.createdBy());
        assertEquals(10, created.items().get(0).expectedQty());
        assertEquals(2, created.items().get(0).reservedQty());
        assertNull(created.items().get(0).countedQty());
        assertNull(created.items().get(0).difference());
        assertTrue(created.referenceNo().length() <= 30);
        assertNotNull(created.snapshotAt());
    }

    @Test
    void rejectsLockedInactiveOrEmptyLocation() {
        location.setLocked(true);
        assertEquals(ErrorCode.LOCATION_LOCKED,
                assertThrows(AppException.class, () -> service.createStocktake(1L)).getCode());
        location.setLocked(false);
        location.setActive(false);
        assertThrows(AppException.class, () -> service.createStocktake(1L));
        location.setActive(true);
        when(inventory.findByLocationIdOrderById(1L)).thenReturn(List.of());
        assertThrows(AppException.class, () -> service.createStocktake(1L));
        verify(sheets, never()).saveAndFlush(any());
    }

    @ParameterizedTest
    @CsvSource({"8,-2", "12,2", "0,-10"})
    void adjustsOnceAndRecordsDirection(int counted, int difference) {
        var response = service.recordCount(41L, count(String.valueOf(counted), " kiểm lại "));
        assertEquals(SUBMITTED, response.status());
        assertEquals(difference, response.items().get(0).difference());
        assertEquals(BigDecimal.TEN, row.getQtyOnHand());
        verifyNoInteractions(movements);
        var approved = service.approveAdjustment(41L, "đã kiểm");
        assertEquals(APPROVED, approved.status());
        assertEquals("manager", approved.reviewedBy());
        assertNotNull(approved.reviewedAt());
        assertThrows(AppException.class, () -> service.approveAdjustment(41L, null));
        assertThrows(AppException.class, () -> service.cancel(41L, "hủy"));
        assertEquals(BigDecimal.valueOf(counted), row.getQtyOnHand());
        verify(movements).append(9L, difference < 0 ? 1L : null, difference > 0 ? 1L : null,
                MovementType.ADJUST, "KK-41", BigDecimal.valueOf(difference), 7L, ledger.now(), "kiểm lại", 7L);
        verifyNoMoreInteractions(movements);
    }

    @Test
    void equalCountNeedsNoReasonOrMovement() {
        service.recordCount(41L, count("10", null));
        assertEquals(APPROVED, service.approveAdjustment(41L, null).status());
        verifyNoInteractions(movements);
    }

    @ParameterizedTest
    @ValueSource(strings = {"-1", "1.5", "2147483648"})
    void rejectsInvalidQty(String qty) {
        assertThrows(AppException.class, () -> service.recordCount(41L, count(qty, "test")));
        assertEquals(COUNTING, sheet.getStatus());
    }

    @Test
    void rejectsMissingCountOrReason() {
        var missing = new Count(List.of(new Item(17L, null, "test")));
        assertThrows(AppException.class, () -> service.recordCount(41L, missing));
        assertThrows(AppException.class, () -> service.recordCount(41L, count("8", "  ")));
        assertNull(sheet.getLines().get(0).getCountedQty());
    }

    @Test
    void rejectsDuplicateForeignOrMissingLinesWithoutPartialUpdate() {
        sheet.snapshot(balance(10, 5));
        sheet.getLines().get(1).setId(18L);
        Item item = new Item(17L, BigDecimal.TEN, null);
        Item other = new Item(19L, BigDecimal.ONE, "test");
        assertThrows(AppException.class, () -> service.recordCount(41L, new Count(List.of(item))));
        assertThrows(AppException.class, () -> service.recordCount(41L, new Count(List.of(item, item))));
        assertThrows(AppException.class, () -> service.recordCount(41L, new Count(List.of(item, other))));
        assertNull(sheet.getLines().get(0).getCountedQty());
    }

    @Test
    void handlesTwoBatchesWithReservationAndOneDifference() {
        Inventory second = balance(10, 5);
        row.setQtyReserved(BigDecimal.valueOf(2));
        sheet.getLines().get(0).setReservedQty(2);
        assertThrows(AppException.class, () -> service.recordCount(41L, count("1", "thiếu")));
        sheet.snapshot(second);
        sheet.getLines().get(1).setId(18L);
        when(inventory.findByLocationIdOrderById(1L)).thenReturn(List.of(second, row));
        service.recordCount(41L, new Count(List.of(new Item(18L, BigDecimal.valueOf(5), null),
                new Item(17L, BigDecimal.valueOf(8), "thiếu"))));
        service.approveAdjustment(41L, null);
        assertEquals(BigDecimal.valueOf(13), row.getQtyOnHand().add(second.getQtyOnHand()));
        assertEquals(BigDecimal.valueOf(2), row.getQtyReserved());
        verify(movements).append(9L, 1L, null, MovementType.ADJUST, "KK-41",
                BigDecimal.valueOf(-2), 7L, ledger.now(), "thiếu", 7L);
        verifyNoMoreInteractions(movements);
    }

    @Test
    void staffCanCountButCannotManage() {
        user.setRole(Role.STAFF);
        assertThrows(AppException.class, () -> service.createStocktake(1L));
        service.recordCount(41L, count("8", "thiếu"));
        assertEquals(ErrorCode.FORBIDDEN,
                assertThrows(AppException.class, () -> service.approveAdjustment(41L, null)).getCode());
        assertThrows(AppException.class, () -> service.cancel(41L, "test"));
        verifyNoInteractions(movements);
    }

    @Test
    void rejectsStaleSnapshotAndNewBatches() {
        service.recordCount(41L, count("8", "test"));
        row.setQtyReserved(BigDecimal.ONE);
        assertThrows(AppException.class, () -> service.approveAdjustment(41L, null));
        row.setQtyReserved(BigDecimal.ZERO);
        row.setQtyOnHand(BigDecimal.ONE);
        assertThrows(AppException.class, () -> service.approveAdjustment(41L, null));
        row.setQtyOnHand(BigDecimal.TEN);
        when(inventory.findByLocationIdOrderById(1L)).thenReturn(List.of(row, balance(11, 2)));
        assertThrows(AppException.class, () -> service.approveAdjustment(41L, null));
        assertEquals(SUBMITTED, sheet.getStatus());
        verifyNoInteractions(movements);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void cancelPreservesManualLockAndStock(boolean submitted) {
        if (submitted) {
            service.recordCount(41L, count("8", "test"));
        }
        location.setLocked(true);
        assertThrows(AppException.class, () -> service.cancel(41L, " "));
        assertEquals(CANCELLED, service.cancel(41L, "sai ô").status());
        assertTrue(location.isLocked());
        assertEquals(BigDecimal.TEN, row.getQtyOnHand());
        assertThrows(AppException.class, () -> service.approveAdjustment(41L, null));
        assertThrows(AppException.class, () -> service.recordCount(41L, count("8", "test")));
        verifyNoInteractions(movements);
    }
}
