package com.warehouse.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class SupplierRequest {
    private SupplierRequest() {}

    public record Write(@NotBlank @Size(max = 150) String name, @Size(max = 20) String phone,
                        @Size(max = 255) String address, @Size(max = 50) String licenseNo,
                        boolean active,
                        // Mã NCC do hệ thống tự cấp (SUP-<id>) vì bảng suppliers không có cột lưu mã; giá trị gửi lên bị bỏ qua.
                        @Size(max = 30) String code) {}
}
