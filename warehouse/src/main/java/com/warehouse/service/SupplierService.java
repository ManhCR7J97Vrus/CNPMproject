package com.warehouse.service;

import com.warehouse.dto.request.SupplierRequest;
import com.warehouse.dto.response.SupplierResponse;
import java.util.List;

public interface SupplierService {
    List<SupplierResponse> listSuppliers();

    /** Tìm mã, tên hoặc số điện thoại chứa q (LIKE '%q%'). q trống thì trả mọi nhà cung cấp. */
    List<SupplierResponse> searchSuppliers(String q);

    SupplierResponse getSupplier(Long id);

    SupplierResponse createSupplier(SupplierRequest.Write request);

    SupplierResponse updateSupplier(Long id, SupplierRequest.Write request);
}
