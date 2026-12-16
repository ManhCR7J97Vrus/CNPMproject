package com.warehouse.entity.enums;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/**
 * Danh sách đơn vị vận chuyển được phép chọn. Lưu vào shipments.carrier_name bằng tên hiển thị,
 * nên thêm đơn vị mới chỉ cần thêm hằng ở đây, không cần đổi database.
 */
public enum Carrier {
    NOIBO("Đội xe nội bộ"),
    GHN("Giao Hàng Nhanh"),
    GHTK("Giao Hàng Tiết Kiệm"),
    VTP("Viettel Post"),
    VNPOST("VNPost"),
    JT("J&T Express");

    private final String displayName;

    Carrier(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }

    public static Optional<Carrier> fromCode(String code) {
        if (code == null) return Optional.empty();
        String normalized = code.strip().toUpperCase(Locale.ROOT);
        return Arrays.stream(values()).filter(carrier -> carrier.name().equals(normalized)).findFirst();
    }
}
