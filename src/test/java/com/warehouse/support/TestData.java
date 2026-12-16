package com.warehouse.support;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.warehouse.entity.Batch;
import com.warehouse.entity.Inventory;
import com.warehouse.entity.Location;
import com.warehouse.entity.Product;
import com.warehouse.entity.Supplier;
import com.warehouse.entity.User;
import com.warehouse.entity.enums.BatchStatus;
import com.warehouse.entity.enums.Role;
import com.warehouse.exception.AppException;
import com.warehouse.exception.ErrorCode;
import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

/** Dữ liệu mẫu cho unit test, lấy theo backupdata.sql để dễ đối chiếu với tài liệu kiểm thử. */
public final class TestData {
    public static final String WAREHOUSE = "Kho trung tâm";

    private TestData() {}

    public static User user(long id, String username, String fullName, Role role) {
        User user = new User();
        user.setId(id);
        user.setUsername(username);
        user.setFullName(fullName);
        user.setRole(role);
        user.setActive(true);
        user.setPasswordHash("{noop}");
        user.setCreatedAt(LocalDateTime.of(2026, 9, 1, 8, 0));
        return user;
    }

    public static User admin() {
        return user(1, "admin", "Nguyễn Văn Quản", Role.ADMIN);
    }

    public static User manager() {
        return user(2, "ql_hoa", "Trần Thị Hoa", Role.MANAGER);
    }

    public static User staff() {
        return user(4, "nv_tuan", "Phạm Anh Tuấn", Role.STAFF);
    }

    public static User customer() {
        return user(7, "kh_minhanh", "Công ty TNHH Siêu thị Minh Anh", Role.CUSTOMER);
    }

    public static User driver() {
        User driver = user(12, "tx_son", "Nguyễn Hữu Sơn", Role.DRIVER);
        driver.setPhone("0923000012");
        return driver;
    }

    public static Principal principal(User user) {
        return user::getUsername;
    }

    public static Product product(long id, String sku, String name, String condition, boolean hasExpiry,
            int alertDays, int minStock) {
        Product product = new Product();
        product.setId(id);
        product.setSkuCode(sku);
        product.setName(name);
        product.setUnit("Thùng");
        product.setStorageCondition(condition);
        product.setHasExpiry(hasExpiry);
        product.setExpiryAlertDays(alertDays);
        product.setMinStock(qty(minStock));
        product.setActive(true);
        return product;
    }

    /** MI-HH-001: hàng khô, có hạn dùng, cảnh báo trước 60 ngày, tồn tối thiểu 50. */
    public static Product noodles() {
        return product(1, "MI-HH-001", "Mì ăn liền Hảo Hảo (thùng 30 gói)", "AMBIENT", true, 60, 50);
    }

    /** SUA-VM-001: hàng lạnh, cảnh báo trước 10 ngày, tồn tối thiểu 200. */
    public static Product milk() {
        return product(3, "SUA-VM-001", "Sữa tươi tiệt trùng 1L", "COLD", true, 10, 200);
    }

    /** BO-DL-001: hàng đông lạnh, tồn tối thiểu 80. */
    public static Product beef() {
        return product(5, "BO-DL-001", "Thịt bò đông lạnh nhập khẩu", "FROZEN", true, 30, 80);
    }

    public static Supplier supplier(long id, String name, boolean active) {
        Supplier supplier = new Supplier();
        supplier.setId(id);
        supplier.setName(name);
        supplier.setActive(active);
        return supplier;
    }

    public static Location location(long id, String code, String condition) {
        Location location = new Location();
        location.setId(id);
        location.setCode(code);
        location.setWarehouseName(WAREHOUSE);
        location.setZoneName(switch (condition) {
            case "COLD" -> "Khu B - Kho lạnh";
            case "FROZEN" -> "Khu C - Kho đông";
            default -> "Khu A - Hàng khô";
        });
        location.setStorageCondition(condition);
        location.setActive(true);
        return location;
    }

    public static Batch batch(long id, Product product, String batchNo, LocalDate expiry, BatchStatus status) {
        Batch batch = new Batch();
        batch.setId(id);
        batch.setProduct(product);
        batch.setBatchNo(batchNo);
        batch.setExpiryDate(expiry);
        batch.setReceivedAt(LocalDateTime.of(2026, 9, 10, 10, 0));
        batch.setStatus(status);
        return batch;
    }

    public static Inventory stock(long id, Batch batch, Location location, int onHand, int reserved) {
        Inventory row = new Inventory();
        row.setId(id);
        row.setBatch(batch);
        row.setLocation(location);
        row.setQtyOnHand(qty(onHand));
        row.setQtyReserved(qty(reserved));
        return row;
    }

    public static BigDecimal qty(long value) {
        return BigDecimal.valueOf(value);
    }

    /** Kiểm tra lỗi nghiệp vụ: đúng mã lỗi và đúng thông báo hiển thị cho người dùng. */
    public static void assertAppError(ThrowingCallable call, ErrorCode code, String message) {
        assertThatThrownBy(call).isInstanceOf(AppException.class)
                .hasMessage(message)
                .satisfies(error -> org.assertj.core.api.Assertions.assertThat(((AppException) error).getCode()).isEqualTo(code));
    }

    /** Kiểm tra lỗi dữ liệu nhập (VALIDATION_ERROR) gắn với đúng trường. */
    public static void assertFieldError(ThrowingCallable call, String field) {
        assertThatThrownBy(call).isInstanceOf(AppException.class)
                .satisfies(error -> {
                    AppException app = (AppException) error;
                    org.assertj.core.api.Assertions.assertThat(app.getCode()).isEqualTo(ErrorCode.VALIDATION_ERROR);
                    org.assertj.core.api.Assertions.assertThat(app.getFields()).containsKey(field);
                });
    }
}
