package com.warehouse.inventory;

import static com.warehouse.support.TestData.assertAppError;
import static com.warehouse.support.TestData.assertFieldError;
import static org.assertj.core.api.Assertions.assertThat;

import com.warehouse.exception.ErrorCode;
import com.warehouse.util.PageUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;

@DisplayName("Module 8 - Phân trang dùng chung (PageUtil)")
class PageUtilTest {

    @Test
    @DisplayName("pageable: chấp nhận biên hợp lệ (size 1, 20, 100) và tính đúng offset")
    void validBoundaries() {
        Pageable min = PageUtil.pageable(0, 1);
        assertThat(min.getPageNumber()).isZero();
        assertThat(min.getPageSize()).isEqualTo(1);
        assertThat(min.getOffset()).isZero();

        Pageable max = PageUtil.pageable(0, 100);
        assertThat(max.getPageNumber()).isZero();
        assertThat(max.getPageSize()).isEqualTo(100);
        assertThat(max.getOffset()).isZero();

        Pageable middle = PageUtil.pageable(2, 20);
        assertThat(middle.getPageNumber()).isEqualTo(2);
        assertThat(middle.getPageSize()).isEqualTo(20);
        assertThat(middle.getOffset()).isEqualTo(40L);
    }

    @Test
    @DisplayName("pageable: page âm bị báo lỗi tại trường page")
    void negativePageRejected() {
        assertFieldError(() -> PageUtil.pageable(-1, 10), "page");
        assertAppError(() -> PageUtil.pageable(-1, 10), ErrorCode.VALIDATION_ERROR, "Trang phải từ 0 trở lên");
        assertFieldError(() -> PageUtil.pageable(-1, 0), "page");
    }

    @Test
    @DisplayName("pageable: size nhỏ hơn 1 hoặc lớn hơn 100 bị báo lỗi tại trường size")
    void outOfRangeSizeRejected() {
        assertFieldError(() -> PageUtil.pageable(0, 0), "size");
        assertAppError(() -> PageUtil.pageable(0, 0), ErrorCode.VALIDATION_ERROR, "Kích thước trang phải từ 1 đến 100");
        assertFieldError(() -> PageUtil.pageable(0, -5), "size");
        assertFieldError(() -> PageUtil.pageable(0, 101), "size");
        assertAppError(() -> PageUtil.pageable(0, 101), ErrorCode.VALIDATION_ERROR, "Kích thước trang phải từ 1 đến 100");
    }
}