package com.warehouse.util;

import com.warehouse.exception.AppException;
import com.warehouse.exception.ErrorCode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.function.Predicate;

/**
 * Sinh mã lô theo quy tắc {SKU}-{yyMMdd}-{STT 3 chữ số}, ví dụ SUA001-261216-001.
 * Ngày lấy theo ngày sản xuất, nếu không có thì lấy ngày nhận hàng.
 */
public final class BatchNoGenerator {
    /** Giới hạn của cột batches.batch_no và inbound_items.batch_no. */
    public static final int MAX_LENGTH = 40;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyMMdd");
    private static final int MAX_SEQUENCE = 999;

    private BatchNoGenerator() {}

    public static String prefix(String skuCode, LocalDate mfgDate, LocalDate receivedDate) {
        LocalDate date = mfgDate != null ? mfgDate : receivedDate;
        String sku = skuCode.strip().toUpperCase(Locale.ROOT).replaceAll("\\s+", "");
        String suffix = "-" + date.format(DATE) + "-";
        int room = MAX_LENGTH - suffix.length() - 3;
        return (sku.length() > room ? sku.substring(0, room) : sku) + suffix;
    }

    /**
     * Trả về mã đầu tiên chưa bị dùng. Bên gọi phải giữ khóa ghi kho để hai yêu cầu không cùng lấy một số.
     */
    public static String next(String prefix, Predicate<String> taken) {
        for (int sequence = 1; sequence <= MAX_SEQUENCE; sequence++) {
            String candidate = prefix + String.format("%03d", sequence);
            if (!taken.test(candidate)) {
                return candidate;
            }
        }
        throw new AppException(ErrorCode.INVALID_STATE, "Đã dùng hết số thứ tự lô cho " + prefix + ". Cần nhập mã lô thủ công");
    }
}
