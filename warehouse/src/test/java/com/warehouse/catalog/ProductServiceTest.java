package com.warehouse.catalog;

import static com.warehouse.support.TestData.assertAppError;
import static com.warehouse.support.TestData.assertFieldError;
import static com.warehouse.support.TestData.milk;
import static com.warehouse.support.TestData.noodles;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.warehouse.dto.request.ProductRequest;
import com.warehouse.dto.response.ProductResponse;
import com.warehouse.entity.Product;
import com.warehouse.exception.ErrorCode;
import com.warehouse.service.impl.ProductServiceImpl;
import com.warehouse.service.impl.ServiceFixtures;
import com.warehouse.service.impl.ServiceFixtures.Repos;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Sort;

@DisplayName("Module 3 - Danh mục hàng hóa (ProductServiceImpl)")
class ProductServiceTest {
    final Repos repos = new Repos();
    ProductServiceImpl service;

    @BeforeEach
    void setUp() {
        service = ServiceFixtures.productService(repos);
    }

    private static ProductRequest.Write request(String sku, String name, String condition, BigDecimal minStock) {
        return new ProductRequest.Write(sku, name, "Đồ uống", "Chai", true, 60, condition, minStock, true, false, null, null);
    }

    @Test
    @DisplayName("Thêm SKU: mã SKU và điều kiện bảo quản được chuẩn hóa chữ hoa")
    void createNormalizesCodes() {
        ProductResponse created = service.createProduct(request(" tra-xa-001 ", "Trà xanh đóng chai 500ml", "ambient", BigDecimal.valueOf(50)));

        assertThat(created.skuCode()).isEqualTo("TRA-XA-001");
        assertThat(created.storageCondition()).isEqualTo("AMBIENT");
        assertThat(created.active()).isTrue();
    }

    @Test
    @DisplayName("Mã SKU đã có thì báo trùng và không lưu")
    void duplicateSku() {
        when(repos.products.existsBySkuCodeIgnoreCaseAndIdNot("MI-HH-001", 0L)).thenReturn(true);

        assertAppError(() -> service.createProduct(request("MI-HH-001", "Mì", "AMBIENT", BigDecimal.TEN)),
                ErrorCode.DUPLICATE, "Mã SKU đã được sử dụng");
        verify(repos.products, never()).save(any());
    }

    @Test
    @DisplayName("Sửa SKU giữ nguyên mã của chính nó không bị coi là trùng")
    void updateKeepsOwnSku() {
        Product existing = noodles();
        when(repos.products.findById(1L)).thenReturn(Optional.of(existing));

        ProductResponse updated = service.updateProduct(1L, request("MI-HH-001", "Mì Hảo Hảo", "AMBIENT", BigDecimal.valueOf(600)));

        verify(repos.products).existsBySkuCodeIgnoreCaseAndIdNot("MI-HH-001", 1L);
        assertThat(updated.minStock()).isEqualByComparingTo("600");
    }

    @Test
    @DisplayName("Điều kiện bảo quản ngoài AMBIENT/COLD/FROZEN/HAZARDOUS bị từ chối")
    void invalidStorageCondition() {
        assertFieldError(() -> service.createProduct(request("TRA-XA-002", "Trà", "WARM", BigDecimal.TEN)), "storageCondition");
    }

    @Test
    @DisplayName("Tồn tối thiểu âm bị từ chối")
    void negativeMinStock() {
        assertFieldError(() -> service.createProduct(request("TRA-XA-002", "Trà", "AMBIENT", BigDecimal.valueOf(-5))), "minStock");
    }

    @Test
    @DisplayName("Tồn tối thiểu có phần lẻ bị từ chối (cột INT)")
    void fractionalMinStock() {
        assertFieldError(() -> service.createProduct(request("TRA-XA-002", "Trà", "AMBIENT", new BigDecimal("2.5"))), "minStock");
    }

    @Test
    @DisplayName("Tên hàng chỉ có khoảng trắng bị từ chối")
    void blankName() {
        assertFieldError(() -> service.createProduct(request("TRA-XA-002", "   ", "AMBIENT", BigDecimal.TEN)), "name");
    }

    @Test
    @DisplayName("Danh mục cho khách hàng chỉ gồm SKU đang hoạt động")
    void catalogHidesInactiveProducts() {
        Product stopped = milk();
        stopped.setActive(false);
        when(repos.products.findAll(any(Sort.class))).thenReturn(List.of(noodles(), stopped));

        assertThat(service.catalog()).extracting(ProductResponse.CatalogItem::skuCode).containsExactly("MI-HH-001");
    }
}
