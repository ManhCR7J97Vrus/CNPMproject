package com.warehouse.catalog;

import static com.warehouse.support.TestData.assertAppError;
import static com.warehouse.support.TestData.assertFieldError;
import static com.warehouse.support.TestData.supplier;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.warehouse.dto.request.SupplierRequest;
import com.warehouse.dto.response.SupplierResponse;
import com.warehouse.entity.Supplier;
import com.warehouse.exception.ErrorCode;
import com.warehouse.service.impl.ServiceFixtures;
import com.warehouse.service.impl.ServiceFixtures.Repos;
import com.warehouse.service.impl.SupplierServiceImpl;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Module 3 - Nhà cung cấp (SupplierServiceImpl)")
class SupplierServiceTest {
    final Repos repos = new Repos();
    SupplierServiceImpl service;

    @BeforeEach
    void setUp() {
        service = ServiceFixtures.supplierService(repos);
        // Giả lập cơ sở dữ liệu cấp id 11 cho nhà cung cấp mới.
        when(repos.suppliers.save(any(Supplier.class))).thenAnswer(call -> {
            Supplier saved = call.getArgument(0);
            if (saved.getId() == null) {
                saved.setId(11L);
            }
            return saved;
        });
    }

    private static SupplierRequest.Write request(String name, String license, boolean active, String code) {
        return new SupplierRequest.Write(name, "0243000011", "20 Khu công nghiệp số 11", license, active, code);
    }

    @Test
    @DisplayName("Mã nhà cung cấp do hệ thống tự cấp SUP-<id> (lỗi Bảng 8 ca 1 đã sửa)")
    void codeIsGeneratedBySystem() {
        SupplierResponse created = service.createSupplier(request("Công ty TNHH Trà Việt", "GP-0011/2026", true, null));

        assertThat(created.code()).isEqualTo("SUP-11");
        assertThat(created.name()).isEqualTo("Công ty TNHH Trà Việt");
        assertThat(created.active()).isTrue();
    }

    @Test
    @DisplayName("Mã do client gửi lên (nếu có) không được dùng, vẫn là SUP-<id>")
    void clientCodeIsIgnored() {
        SupplierResponse created = service.createSupplier(request("Công ty TNHH Trà Việt", null, true, "NCC-TV"));

        assertThat(created.code()).isEqualTo("SUP-11");
    }

    @Test
    @DisplayName("Số giấy phép trùng nhà cung cấp khác bị từ chối")
    void duplicateLicense() {
        when(repos.suppliers.existsByLicenseNoIgnoreCaseAndIdNot("GP-0001/2024", 0L)).thenReturn(true);

        assertAppError(() -> service.createSupplier(request("Công ty X", "GP-0001/2024", true, null)),
                ErrorCode.DUPLICATE, "Số giấy phép nhà cung cấp đã dùng");
        verify(repos.suppliers, never()).save(any());
    }

    @Test
    @DisplayName("Sửa nhà cung cấp: giữ giấy phép của chính nó, chuyển sang ngừng hoạt động")
    void updateAndDeactivate() {
        when(repos.suppliers.findById(1L)).thenReturn(Optional.of(supplier(1, "Công ty TNHH Thực phẩm Bình Minh", true)));

        SupplierResponse updated = service.updateSupplier(1L, request("Công ty TNHH Thực phẩm Bình Minh", "GP-0001/2024", false, null));

        verify(repos.suppliers).existsByLicenseNoIgnoreCaseAndIdNot("GP-0001/2024", 1L);
        assertThat(updated.active()).isFalse();
        assertThat(updated.code()).isEqualTo("SUP-1");
    }

    @Test
    @DisplayName("Tên nhà cung cấp chỉ có khoảng trắng bị từ chối")
    void blankName() {
        assertFieldError(() -> service.createSupplier(request("   ", null, true, null)), "name");
    }
}
