package com.warehouse.location;

import static com.warehouse.support.TestData.WAREHOUSE;
import static com.warehouse.support.TestData.assertAppError;
import static com.warehouse.support.TestData.assertFieldError;
import static com.warehouse.support.TestData.location;
import static com.warehouse.support.TestData.milk;
import static com.warehouse.support.TestData.noodles;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.warehouse.dto.request.LocationRequest;
import com.warehouse.dto.response.LocationResponse;
import com.warehouse.entity.Location;
import com.warehouse.exception.ErrorCode;
import com.warehouse.service.impl.LocationServiceImpl;
import com.warehouse.service.impl.ServiceFixtures;
import com.warehouse.service.impl.ServiceFixtures.Repos;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Sort;

@DisplayName("Module 4 - Vị trí kho (LocationServiceImpl)")
class LocationServiceTest {
    static final String HAS_STOCK = "Không đổi địa chỉ, hồ sơ hoặc loại ô đã có sổ tồn";
    static final String DRY_ZONE = "Khu A - Hàng khô";

    final Repos repos = new Repos();
    LocationServiceImpl service;
    Location a0101;
    Location a0104;

    @BeforeEach
    void setUp() {
        a0101 = location(1, "A-01-01", "AMBIENT");
        a0104 = location(4, "A-01-04", "AMBIENT");
        when(repos.locations.findAll()).thenReturn(List.of(a0101, a0104));
        when(repos.locations.findById(1L)).thenReturn(Optional.of(a0101));
        when(repos.locations.findById(4L)).thenReturn(Optional.of(a0104));
        when(repos.inventory.existsByLocationId(1L)).thenReturn(true);
        when(repos.inventory.existsByLocationId(4L)).thenReturn(true);
        service = ServiceFixtures.locationService(repos);
    }

    private static LocationRequest.Write request(String code, String warehouse, String condition, boolean locked) {
        return new LocationRequest.Write(code, warehouse, DRY_ZONE, condition, true, null, false, locked);
    }

    @Test
    @DisplayName("Thêm ô: mã ô viết hoa, tên kho giữ nguyên cách viết")
    void createKeepsWarehouseName() {
        when(repos.locations.findAll()).thenReturn(List.of());

        LocationResponse created = service.createLocation(request("a-03-01", " Kho phụ Hải Phòng ", "AMBIENT", false));

        assertThat(created.code()).isEqualTo("A-03-01");
        assertThat(created.warehouseName()).isEqualTo("Kho phụ Hải Phòng");
    }
    @Test
    @DisplayName("Từ chối tên kho chỉ có khoảng trắng")
    void rejectsBlankWarehouseName() {
        assertFieldError(() -> service.createLocation(request("A-03-02", "   ", "AMBIENT", false)),
                "warehouseName");
        verify(repos.locations, never()).save(any());
    }

    @Test
    @DisplayName("Gõ tên kho khác chữ hoa thường thì dùng đúng tên kho đã có (lỗi Bảng 9 đã sửa)")
    void reusesExistingWarehouseName() {
        LocationResponse created = service.createLocation(request("A-03-01", "KHO TRUNG TÂM", "AMBIENT", false));

        assertThat(created.warehouseName()).isEqualTo(WAREHOUSE);
    }

    @Test
    @DisplayName("Khóa ô đang có hàng mà không đổi gì khác thì được phép (lỗi Bảng 9 ca 5 đã sửa)")
    void lockCellWithStock() {
        LocationResponse saved = service.updateLocation(4L, request("A-01-04", WAREHOUSE, "AMBIENT", true));

        assertThat(saved.locked()).isTrue();
        assertThat(a0104.isLocked()).isTrue();
    }

    @Test
    @DisplayName("Đổi điều kiện bảo quản của ô đang có hàng bị chặn")
    void cannotChangeConditionOfCellWithStock() {
        assertAppError(() -> service.updateLocation(1L, request("A-01-01", WAREHOUSE, "COLD", false)),
                ErrorCode.INVALID_STATE, HAS_STOCK);
        assertThat(a0101.getStorageCondition()).isEqualTo("AMBIENT");
    }

    @Test
    @DisplayName("Đổi sang kho khác cho ô đang có hàng bị chặn")
    void cannotMoveCellWithStockToOtherWarehouse() {
        when(repos.locations.findAll()).thenReturn(List.of(a0101));

        assertAppError(() -> service.updateLocation(1L, request("A-01-01", "Kho phụ Hải Phòng", "AMBIENT", false)),
                ErrorCode.INVALID_STATE, HAS_STOCK);
    }

    @Test
    @DisplayName("Ô trống thì đổi được điều kiện bảo quản")
    void emptyCellCanChangeCondition() {
        when(repos.inventory.existsByLocationId(1L)).thenReturn(false);

        assertThat(service.updateLocation(1L, request("A-01-01", WAREHOUSE, "COLD", false)).storageCondition())
                .isEqualTo("COLD");
    }

    @Test
    @DisplayName("Mã ô trùng bị từ chối")
    void duplicateCode() {
        when(repos.locations.existsByCodeIgnoreCaseAndIdNot("A-01-01", 0L)).thenReturn(true);

        assertAppError(() -> service.createLocation(request("a-01-01", WAREHOUSE, "AMBIENT", false)),
                ErrorCode.DUPLICATE, "Mã ô đã dùng");
        verify(repos.locations, never()).save(any());
    }

    @Test
    @DisplayName("Điều kiện bảo quản không hợp lệ bị từ chối")
    void invalidCondition() {
        assertFieldError(() -> service.createLocation(request("A-03-02", WAREHOUSE, "WARM", false)), "storageCondition");
    }

    @Test
    @DisplayName("Gợi ý ô: chỉ ô đang mở, không khóa và đúng điều kiện bảo quản của SKU")
    void suggestsOnlySuitableCells() {
        Location locked = location(6, "A-02-02", "AMBIENT");
        locked.setLocked(true);
        Location inactive = location(7, "A-02-03", "AMBIENT");
        inactive.setActive(false);
        Location cold = location(8, "B-01-02", "COLD");
        when(repos.products.findById(1L)).thenReturn(Optional.of(noodles()));
        when(repos.products.findById(3L)).thenReturn(Optional.of(milk()));
        when(repos.locations.findAll(any(Sort.class))).thenReturn(List.of(a0101, locked, inactive, cold));

        assertThat(service.suggestLocations(1L, null, false)).extracting(LocationResponse::code).containsExactly("A-01-01");
        assertThat(service.suggestLocations(3L, null, false)).extracting(LocationResponse::code).containsExactly("B-01-02");
    }
}
