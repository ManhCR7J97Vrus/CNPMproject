package com.warehouse.service;

import com.warehouse.dto.request.ProductRequest;
import com.warehouse.dto.response.ProductResponse;
import java.util.List;

public interface ProductService {
    List<ProductResponse.CatalogItem> catalog();

    List<ProductResponse> listProducts();

    /** Tìm SKU, tên hoặc nhóm hàng chứa q (LIKE '%q%'). q trống thì trả mọi SKU. */
    List<ProductResponse> searchProducts(String q);

    ProductResponse getProduct(Long id);

    ProductResponse createProduct(ProductRequest.Write request);

    ProductResponse updateProduct(Long id, ProductRequest.Write request);
}
