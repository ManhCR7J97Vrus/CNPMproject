package com.warehouse.inventory;

import static com.warehouse.support.TestData.assertAppError;
import static org.assertj.core.api.Assertions.assertThat;

import com.warehouse.exception.ErrorCode;
import com.warehouse.util.BatchNoGenerator;
import java.time.LocalDate;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Module 8 - Sinh mã lô tự động (BatchNoGenerator)")
class BatchNoGeneratorTest {

    @Test
    @DisplayName("prefix: ưu tiên ngày sản xuất thay vì ngày nhận hàng")
    void prefixPrefersMfgDate() {
        LocalDate mfg = LocalDate.of(2026, 12, 16);
        LocalDate received = LocalDate.of(2026, 12, 20);

        assertThat(BatchNoGenerator.prefix("SUA001", mfg, received)).isEqualTo("SUA001-261216-");
    }

    @Test
    @DisplayName("prefix: không có ngày sản xuất thì lấy ngày nhận hàng")
    void prefixFallsBackToReceivedDate() {
        LocalDate received = LocalDate.of(2026, 12, 1);

        assertThat(BatchNoGenerator.prefix("MI-HH-001", null, received)).isEqualTo("MI-HH-001-261201-");
    }

    @Test
    @DisplayName("prefix: chuẩn hóa chữ hoa và bỏ mọi khoảng trắng trong SKU")
    void prefixNormalizesSku() {
        assertThat(BatchNoGenerator.prefix("  sua 001\t\nb  ", LocalDate.of(2026, 1, 5), null))
                .isEqualTo("SUA001B-260105-");
    }

    @Test
    @DisplayName("prefix: SKU dài đúng 29 ký tự được giữ nguyên, mã đầy đủ đúng 40 ký tự")
    void prefixKeepsSkuAtMaxRoom() {
        String sku29 = "A".repeat(29);
        String prefix = BatchNoGenerator.prefix(sku29, LocalDate.of(2026, 12, 17), null);
        String full = BatchNoGenerator.next(prefix, code -> false);

        assertThat(prefix).isEqualTo(sku29 + "-261217-");
        assertThat(full).isEqualTo(sku29 + "-261217-001");
        assertThat(full).hasSize(BatchNoGenerator.MAX_LENGTH);
    }

    @Test
    @DisplayName("prefix: SKU quá dài được cắt còn 29 ký tự để không tràn giới hạn cột 40 ký tự")
    void prefixTruncatesLongSku() {
        String longSku = "A".repeat(28) + "BCDEFGH";
        String prefix = BatchNoGenerator.prefix(longSku, LocalDate.of(2026, 12, 17), null);
        String full = BatchNoGenerator.next(prefix, code -> false);

        assertThat(prefix).isEqualTo("A".repeat(28) + "B-261217-");
        assertThat(full).hasSize(BatchNoGenerator.MAX_LENGTH);
    }

    @Test
    @DisplayName("next: chọn số 001 khi chưa có mã nào bị dùng")
    void nextStartsAt001() {
        assertThat(BatchNoGenerator.next("SUA001-261216-", code -> false))
                .isEqualTo("SUA001-261216-001");
    }

    @Test
    @DisplayName("next: chọn số trống nhỏ nhất khi có mã đã dùng")
    void nextPicksFirstAvailableGap() {
        Set<String> taken = Set.of("SUA001-261216-001", "SUA001-261216-003");

        assertThat(BatchNoGenerator.next("SUA001-261216-", taken::contains))
                .isEqualTo("SUA001-261216-002");
    }

    @Test
    @DisplayName("next: vẫn cấp được số biên 999 nếu các số trước đã dùng hết")
    void nextAllows999() {
        assertThat(BatchNoGenerator.next("SUA001-261216-", code -> !code.endsWith("999")))
                .isEqualTo("SUA001-261216-999");
    }

    @Test
    @DisplayName("next: báo INVALID_STATE khi đã dùng hết 999 số thứ tự")
    void nextThrowsWhenExhausted() {
        assertAppError(
                () -> BatchNoGenerator.next("SUA001-261216-", code -> true),
                ErrorCode.INVALID_STATE,
                "Đã dùng hết số thứ tự lô cho SUA001-261216-. Cần nhập mã lô thủ công");
    }
}