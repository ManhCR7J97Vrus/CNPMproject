package com.warehouse.mapper;

import com.warehouse.dto.response.ProductResponse;
import com.warehouse.entity.Product;
import com.warehouse.entity.Supplier;

public interface ProductMapper {
    static ProductResponse toResponse(Product product) {
        return new ProductResponse(product.getId(), product.getSkuCode(), product.getName(), product.getCategory(),
                product.getUnit(), product.isHasExpiry(), product.getExpiryAlertDays(), product.getMinStock(),
                product.getStorageCondition(), product.isActive(), product.isPerishable(), product.getIsolationGroup(),
                product.getSuppliers().stream().map(Supplier::getId).sorted().toList());
    }
}
