package com.warehouse.inventory;

import static com.warehouse.support.TestData.assertAppError;
import static com.warehouse.support.TestData.assertFieldError;
import static com.warehouse.support.TestData.batch;
import static com.warehouse.support.TestData.location;
import static com.warehouse.support.TestData.noodles;
import static com.warehouse.support.TestData.qty;
import static com.warehouse.support.TestData.staff;
import static com.warehouse.support.TestData.stock;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.warehouse.dto.request.MovementRequest;
import com.warehouse.entity.Batch;
import com.warehouse.entity.Inventory;
import com.warehouse.entity.InventoryMovement;
import com.warehouse.entity.Location;
import com.warehouse.entity.User;
import com.warehouse.entity.enums.BatchStatus;
import com.warehouse.entity.enums.MovementType;
import com.warehouse.exception.ErrorCode;
import com.warehouse.service.impl.MovementServiceImpl;
import com.warehouse.service.impl.ServiceFixtures;
import com.warehouse.service.impl.ServiceFixtures.Repos;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

@DisplayName("Module 8 - Chuyển ô lưu trữ (MovementServiceImpl)")
class StockTransferTest {
    final Repos repos = new Repos();
    MovementServiceImpl service;
    User staff;
    Batch mi2509a;
    Location a0101;
    Location a0301;
    Inventory source;

    @BeforeEach
    void setUp() {
        staff = staff();
        ServiceFixtures.signIn(repos, staff);
        mi2509a = batch(1, noodles(), "MI2509-A", LocalDate.of(2027, 4, 30), BatchStatus.OK);
        a0101 = location(1, "A-01-01", "AMBIENT");
        a0301 = location(13, "A-03-01", "AMBIENT");
        Location a0202 = location(6, "A-02-02", "AMBIENT");
        a0202.setLocked(true);
        source = stock(1, mi2509a, a0101, 500, 60);
        when(repos.batches.findById(1L)).thenReturn(Optional.of(mi2509a));
        when(repos.locations.findById(1L)).thenReturn(Optional.of(a0101));
        when(repos.locations.findById(13L)).thenReturn(Optional.of(a0301));
        when(repos.locations.findById(6L)).thenReturn(Optional.of(a0202));
        when(repos.locations.findById(8L)).thenReturn(Optional.of(location(8, "B-01-02", "COLD")));
        when(repos.inventory.findByBatchIdAndLocationIdForUpdate(1L, 1L)).thenReturn(Optional.of(source));
        // Sau khi chuyển, service đọc lại dòng sổ vừa ghi để trả về.
        InventoryMovement written = mock(InventoryMovement.class);
        when(written.getBatch()).thenReturn(mi2509a);
        when(written.getFromLocation()).thenReturn(a0101);
        when(written.getToLocation()).thenReturn(a0301);
        when(written.getMovementType()).thenReturn(MovementType.TRANSFER);
        when(written.getChangeQty()).thenReturn(qty(100));
        when(written.getCreatedBy()).thenReturn(staff);
        when(repos.movements.findByReferenceNoIgnoreCaseOrderByCreatedAtAscIdAsc(anyString())).thenReturn(List.of(written));
        service = ServiceFixtures.movementService(repos);
    }

    @AfterEach
    void tearDown() {
        ServiceFixtures.signOut();
    }

    private static MovementRequest.Transfer transfer(long to, BigDecimal quantity) {
        return new MovementRequest.Transfer(1L, 1L, to, quantity, "Sắp xếp lại kệ");
    }

    @Test
    @DisplayName("Chuyển 100 sang ô trống: ô nguồn giảm, ô đích tăng, ghi sổ Chuyển ô với chứng từ DC-…")
    void transferToEmptyCell() {
        service.transferStock(transfer(13, qty(100)));

        ArgumentCaptor<Inventory> created = ArgumentCaptor.forClass(Inventory.class);
        verify(repos.inventory).save(created.capture());
        assertThat(source.getQtyOnHand()).isEqualByComparingTo("400");
        assertThat(source.getQtyReserved()).isEqualByComparingTo("60");
        assertThat(created.getValue().getLocation()).isSameAs(a0301);
        assertThat(created.getValue().getQtyOnHand()).isEqualByComparingTo("100");
        verify(repos.movements).append(eq(1L), eq(1L), eq(13L), eq(MovementType.TRANSFER), startsWith("DC-"),
                eq(qty(100)), eq(staff.getId()), any(), eq("Sắp xếp lại kệ"), isNull());
    }

    @Test
    @DisplayName("Chuyển quá số khả dụng (500 tồn - 60 giữ = 440) thì báo tối đa 440")
    void moreThanAvailable() {
        assertAppError(() -> service.transferStock(transfer(13, qty(500))),
                ErrorCode.INSUFFICIENT_STOCK, "Số có thể chuyển tối đa là 440");
        assertThat(source.getQtyOnHand()).isEqualByComparingTo("500");
    }

    @Test
    @DisplayName("Ô nguồn và ô đích trùng nhau thì bị từ chối")
    void sameCell() {
        assertAppError(() -> service.transferStock(transfer(1, qty(10))),
                ErrorCode.INVALID_STATE, "Ô nguồn và ô đích phải khác nhau");
    }

    @Test
    @DisplayName("Ô đích đang khóa thì bị từ chối")
    void lockedDestination() {
        assertAppError(() -> service.transferStock(transfer(6, qty(10))), ErrorCode.LOCATION_LOCKED, "Ô A-02-02 đang bị khóa");
    }

    @Test
    @DisplayName("Ô đích sai điều kiện bảo quản (hàng khô vào kho lạnh) thì bị từ chối")
    void wrongConditionDestination() {
        assertAppError(() -> service.transferStock(transfer(8, qty(10))),
                ErrorCode.INVALID_DESTINATION, "Ô B-01-02 không hoạt động hoặc sai điều kiện bảo quản");
        verify(repos.movements, never()).append(anyLong(), any(), any(), any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("Số lượng có phần lẻ bị từ chối")
    void fractionalQuantity() {
        assertFieldError(() -> service.transferStock(transfer(13, new BigDecimal("10.5"))), "quantity");
    }
}
