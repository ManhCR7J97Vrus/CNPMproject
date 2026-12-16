package com.warehouse.service.impl;

import com.warehouse.dto.request.ProductRequest;
import com.warehouse.dto.response.ProductResponse;
import com.warehouse.entity.Product;
import com.warehouse.exception.AppException;
import com.warehouse.exception.ErrorCode;
import com.warehouse.mapper.ProductMapper;
import com.warehouse.repository.ProductRepository;
import com.warehouse.repository.SupplierRepository;
import com.warehouse.service.ProductService;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static com.warehouse.util.WarehouseRules.*;

@Service
@Transactional
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {
    private final ProductRepository products;
    private final SupplierRepository suppliers;
    private final StockWriteLock lock;
    private final StorageRules storage;

    @Override
    @Transactional(readOnly = true)
    public List<ProductResponse> listProducts() {
        return products.findAll(Sort.by("skuCode")).stream().map(ProductMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductResponse> searchProducts(String q) {
        String pattern = likePattern(q);
        return pattern == null ? listProducts() : products.search(pattern).stream().map(ProductMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductResponse.CatalogItem> catalog() {
        return products.findAll(Sort.by("skuCode")).stream().filter(Product::isActive)
                .map(p -> new ProductResponse.CatalogItem(p.getId(), p.getSkuCode(), p.getName(), p.getUnit(), p.getStorageCondition())).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponse getProduct(Long id) {
        return ProductMapper.toResponse(find(id));
    }

    @Override
    public ProductResponse createProduct(ProductRequest.Write request) {
        lock.acquire();
        return write(new Product(), request);
    }

    @Override
    public ProductResponse updateProduct(Long id, ProductRequest.Write request) {
        lock.acquire();
        return write(find(id), request);
    }

    private ProductResponse write(Product product, ProductRequest.Write request) {
        String sku = code(request.skuCode(), "skuCode");
        if (products.existsBySkuCodeIgnoreCaseAndIdNot(sku, product.getId() == null ? 0L : product.getId())) {
            throw new AppException(ErrorCode.DUPLICATE, "skuCode", "Mã SKU đã được sử dụng");
        }
        String profile = storage.profileCode(request.storageCondition());
        product.setSkuCode(sku);
        product.setName(text(request.name(), "name"));
        product.setCategory(optional(request.category()));
        product.setUnit(text(request.unit(), "unit"));
        product.setHasExpiry(request.hasExpiry());
        product.setExpiryAlertDays(request.expiryAlertDays());
        BigDecimal minimum = amount(request.minStock(), "minStock");
        require(minimum.stripTrailingZeros().scale() <= 0 && minimum.compareTo(new BigDecimal("2147483647")) <= 0,
                "minStock", "Database hiện tại chỉ hỗ trợ tồn tối thiểu là số nguyên trong giới hạn INT");
        product.setMinStock(minimum);
        product.setStorageCondition(profile);
        product.setActive(request.active());
        require(!request.perishable(), "perishable", "Database hiện tại không có cột perishable riêng");
        require(optional(request.isolationGroup()) == null, "isolationGroup", "Database hiện tại không lưu nhóm cách ly");
        product.setPerishable(false);
        product.setIsolationGroup(null);
        if (request.supplierIds() != null) {
            var ids = new HashSet<>(request.supplierIds());
            var selected = suppliers.findAllById(ids);
            require(selected.size() == ids.size(), "supplierIds", "Nhà cung cấp không tồn tại");
            product.getSuppliers().clear();
            product.getSuppliers().addAll(selected);
        }
        return ProductMapper.toResponse(products.save(product));
    }

    private Product find(Long id) {
        return products.findById(id).orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy SKU"));
    }
}
