package com.warehouse.inventory;

import static com.warehouse.support.TestData.assertFieldError;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.warehouse.exception.AppException;
import com.warehouse.exception.ErrorCode;
import com.warehouse.util.WarehouseRules;
import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Module 8 - Quy tắc dữ liệu dùng chung (WarehouseRules)")
class WarehouseRulesTest {

    @Test
    @DisplayName("optional: chuỗi rỗng hoặc toàn khoảng trắng thành null, còn lại bỏ khoảng trắng hai đầu")
    void optional() {
        assertThat(WarehouseRules.optional(null)).isNull();
        assertThat(WarehouseRules.optional("   ")).isNull();
        assertThat(WarehouseRules.optional("  Kho trung tâm ")).isEqualTo("Kho trung tâm");
    }

    @Test
    @DisplayName("text: bắt buộc nhập, báo lỗi đúng tên trường")
    void text() {
        assertThat(WarehouseRules.text(" Chai ", "unit")).isEqualTo("Chai");
        assertFieldError(() -> WarehouseRules.text(" ", "unit"), "unit");
    }

    @Test
    @DisplayName("code: mã được viết hoa")
    void code() {
        assertThat(WarehouseRules.code(" mi-hh-001 ", "skuCode")).isEqualTo("MI-HH-001");
    }

    @Test
    @DisplayName("amount: không âm, tối đa 15 chữ số nguyên và 3 chữ số thập phân")
    void amount() {
        assertThat(WarehouseRules.amount(new BigDecimal("12.345"), "qty")).isEqualByComparingTo("12.345");
        assertFieldError(() -> WarehouseRules.amount(new BigDecimal("-1"), "qty"), "qty");
        assertFieldError(() -> WarehouseRules.amount(new BigDecimal("1.2345"), "qty"), "qty");
        assertFieldError(() -> WarehouseRules.amount(new BigDecimal("1234567890123456"), "qty"), "qty");
        assertFieldError(() -> WarehouseRules.amount(null, "qty"), "qty");
    }

    @Test
    @DisplayName("positive: phải lớn hơn 0")
    void positive() {
        assertThat(WarehouseRules.positive(BigDecimal.ONE, "qty")).isEqualByComparingTo("1");
        assertFieldError(() -> WarehouseRules.positive(BigDecimal.ZERO, "qty"), "qty");
    }

    @Test
    @DisplayName("state: điều kiện sai thì báo lỗi trạng thái kèm thông báo")
    void state() {
        assertThatThrownBy(() -> WarehouseRules.state(false, "Đơn không còn chờ duyệt"))
                .isInstanceOf(AppException.class).hasMessage("Đơn không còn chờ duyệt")
                .extracting(e -> ((AppException) e).getCode()).isEqualTo(ErrorCode.INVALID_STATE);
    }

    @Test
    @DisplayName("documentNo: tiền tố + 24 ký tự, mỗi lần một số khác nhau")
    void documentNo() {
        String first = WarehouseRules.documentNo("PN");

        assertThat(first).matches("PN-[0-9a-f]{24}");
        assertThat(WarehouseRules.documentNo("PN")).isNotEqualTo(first);
    }

    @Test
    @DisplayName("likePattern: chuỗi rỗng trả null; chuẩn hóa chữ thường và escape !, %, _")
    void likePattern() {
        assertThat(WarehouseRules.LIKE_ESCAPE).isEqualTo('!');
        assertThat(WarehouseRules.likePattern(null)).isNull();
        assertThat(WarehouseRules.likePattern("")).isNull();
        assertThat(WarehouseRules.likePattern("   \t ")).isNull();
        assertThat(WarehouseRules.likePattern("  MI-HH  ")).isEqualTo("%mi-hh%");
        assertThat(WarehouseRules.likePattern("100%_!a")).isEqualTo("%100!%!_!!a%");
        assertThat(WarehouseRules.likePattern("  Sua-VM_01% !  ")).isEqualTo("%sua-vm!_01!% !!%");
        assertThat(WarehouseRules.likePattern("Kho Trung Tâm")).isEqualTo("%kho trung tâm%");
    }

    @Test
    @DisplayName("containsText: lọc chứa chuỗi không phân biệt hoa thường, bỏ qua khi filter trống")
    void containsText() {
        assertThat(WarehouseRules.containsText(null, null)).isTrue();
        assertThat(WarehouseRules.containsText("   ", "MI-HH-001")).isTrue();
        assertThat(WarehouseRules.containsText("   ", null)).isTrue();
        assertThat(WarehouseRules.containsText("mi-hh", null)).isFalse();
        assertThat(WarehouseRules.containsText("  sua-vm  ", "SUA-VM-001")).isTrue();
        assertThat(WarehouseRules.containsText("kho trung tâm", "KHO TRUNG TÂM")).isTrue();
        assertThat(WarehouseRules.containsText("%", "MI-HH-001")).isFalse();
        assertThat(WarehouseRules.containsText("_", "MI-HH-001")).isFalse();
        assertThat(WarehouseRules.containsText("%", "Giảm 50%")).isTrue();
    }
}
