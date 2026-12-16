package com.warehouse.util;

import com.warehouse.exception.AppException;
import com.warehouse.exception.ErrorCode;
import java.math.BigDecimal;
import java.util.Locale;
import java.util.UUID;

public final class WarehouseRules {
    private WarehouseRules() {}

    public static String optional(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    public static String text(String value, String field) {
        String result = optional(value);
        require(result != null, field, "Cần nhập " + field);
        return result;
    }

    public static String code(String value, String field) {
        return text(value, field).toUpperCase(Locale.ROOT);
    }

    public static void require(boolean valid, String field, String message) {
        if (!valid) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, field, message);
        }
    }

    public static void state(boolean valid, String message) {
        if (!valid) {
            throw new AppException(ErrorCode.INVALID_STATE, message);
        }
    }

    /** Ký tự escape dùng chung cho mọi truy vấn LIKE. Không dùng '\' vì MySQL coi '\' là escape trong chuỗi SQL. */
    public static final char LIKE_ESCAPE = '!';

    /**
     * Chuyển chuỗi người dùng nhập thành mẫu cho {@code LIKE '%…%' ESCAPE '!'}, chữ thường.
     * Trả về null nếu chuỗi trống để truy vấn bỏ qua điều kiện. Ký tự %, _ và ! được escape
     * để người dùng nhập "%" không trả về mọi dòng.
     */
    public static String likePattern(String value) {
        String text = optional(value);
        if (text == null) return null;
        String escaped = text.toLowerCase(Locale.ROOT)
                .replace("!", "!!").replace("%", "!%").replace("_", "!_");
        return "%" + escaped + "%";
    }

    /** So khớp chứa chuỗi, không phân biệt hoa thường. Dùng khi phải lọc trong bộ nhớ, cho kết quả như LIKE '%…%'. */
    public static boolean containsText(String filter, String value) {
        String text = optional(filter);
        return text == null || (value != null && value.toLowerCase(Locale.ROOT).contains(text.toLowerCase(Locale.ROOT)));
    }

    public static String documentNo(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().replace("-", "").substring(0, 24);
    }

    public static BigDecimal amount(BigDecimal value, String field) {
        require(value != null && value.signum() >= 0, field, "Giá trị phải từ 0 trở lên");
        BigDecimal normalized = value.stripTrailingZeros();
        require(normalized.scale() <= 3 && normalized.precision() - normalized.scale() <= 15,
                field, "Chỉ chấp nhận tối đa 15 chữ số nguyên và 3 chữ số thập phân");
        return value;
    }

    public static BigDecimal positive(BigDecimal value, String field) {
        require(amount(value, field).signum() > 0, field, "Số lượng phải lớn hơn 0");
        return value;
    }
}
