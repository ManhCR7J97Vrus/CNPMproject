package com.warehouse.dto.response;

public record SupplierResponse(
        Long id,
        String name,
        String phone,
        String address,
        String licenseNo,
        boolean active,
        String code) {
    public record Option(Long id, String code, String name, boolean active) {
    }
}
