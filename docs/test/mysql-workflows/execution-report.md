# Báo cáo thực thi kiểm thử

Người lập: Nguyễn Việt Anh. Người kiểm tra chéo: Nguyễn Hải Đăng.

## 1. Kết luận ngắn

- 127 unit test đạt (0 thất bại, 0 lỗi, 0 bỏ qua) trên SHA `79b6300`.
- 12 test tích hợp vẫn chưa chạy được. Lượt 2 (không profile) lỗi Flyway, BUG-02. Lượt 4 (profile `dev`) nạp được context nhưng `@BeforeAll signIn()` thất bại ngay ở `login("admin")` với HTTP 401 (BUG-03), nên không ca nào trong 12 ca được thực thi. BUG-01 vẫn chưa được kiểm chứng vì `signIn()` chưa tới bước đăng nhập `supplier` và `dispatcher`.
- Kịch bản E2E 5 bước chưa thực hiện. Ứng dụng đã khởi động được trên MySQL thử với profile `dev` (smoke), nhưng log không có lệnh gọi API nào.
- Kiểm kê/điều chỉnh (US19–US20): chặn, chưa có mã.


## 2. Tổng hợp theo loại

| Loại | Khai báo | Đạt | Thất bại | Lỗi thực thi | Bỏ qua | Chưa chạy được | Nguyên nhân / người theo dõi |
|---|---:|---:|---:|---:|---:|---:|---|
| Unit | 127 | 127 | 0 | 0 | 0 | 0 | — |
| Tích hợp MySQL | 12 | 0 | 0 | 0 (cấp lớp: 1, ở `@BeforeAll`) | 0 | 12 | Lượt 2: BUG-02. Lượt 4: BUG-03 (đăng nhập `admin` 401). Việt Anh |
| UI (Đăng) | 16 | | | | | 16 | Chưa có kết quả; UI-16 chặn vì chưa có kiểm kê. Hải Đăng |
| E2E kịch bản chung | 5 bước | 0 | 0 | 0 | 0 | 5 | Chưa gọi API. Bước 5 chặn US19–US20. Việt Anh |
| Kiểm kê/điều chỉnh (KT-28, KT-29) | 0 | — | — | — | — | — | Chưa có mã và test. Kiều Tiến Mạnh |


### Các lượt chạy

| # | Lệnh | Điều kiện | Kết quả |
|---|---|---|---|
| 1 | `mvn clean test` | Không đặt `WAREHOUSE_MYSQL_TEST` | `Tests run: 139, Failures: 0, Errors: 0, Skipped: 12`, BUILD SUCCESS (38 giây). 12 ca bỏ qua là `WarehouseWorkflowTest` |
| 2 | `mvn clean verify` | `WAREHOUSE_MYSQL_TEST=true`, `DB_*` trỏ `127.0.0.1:3307/warehouse_test`, không đặt profile (log: `No active profile set, falling back to 1 default profile: "default"`) | `Tests run: 128, Failures: 0, Errors: 1, Skipped: 0`, BUILD FAILURE |
| 3 | `mvn spring-boot:run` | `SPRING_PROFILES_ACTIVE=dev`, `WAREHOUSE_DEMO=true`, cổng 8091 | Khởi động thành công (`Started WarehouseApplication in 7.467 seconds`, Tomcat cổng 8091). Chạy khoảng 17 phút rồi dừng, BUILD SUCCESS. Không có log gọi API |

| 4 | `mvn clean verify` | Schema thử nạp lại từ dump (container mới), `WAREHOUSE_MYSQL_TEST=true`, `SPRING_PROFILES_ACTIVE=dev`, `WAREHOUSE_ADMIN_PASSWORD=KhoTest2026`; 13:23 | Context nạp được (profile `dev`, MySQL 8.4.13). 127 unit đạt. `WarehouseWorkflowTest.signIn:59` → `login("admin")`: `POST /auth/login` trả 401 `UNAUTHORIZED`, mong đợi 200. `Tests run: 128, Failures: 0, Errors: 1`, BUILD FAILURE (17,6 giây) |

Lượt 1 không phải bằng chứng đạt cho tích hợp, vì 12 ca bị bỏ qua (BUILD SUCCESS ở lượt này là điều kiện R-04 trong test plan).

## 3. Chi tiết theo lớp test (lượt 1 và lượt 2 đều cho cùng kết quả unit)

| Lớp | Khai báo | Tests run | Failures | Errors | Skipped | Kịch bản |
|---|---:|---:|---:|---:|---:|---|
| `auth/AuthServiceTest` | 6 | 6 | 0 | 0 | 0 | KT-01 |
| `auth/JwtServiceTest` | 6 | 6 | 0 | 0 | 0 | KT-01 |
| `user/UserServiceTest` | 14 | 14 | 0 | 0 | 0 | KT-02 |
| `catalog/ProductServiceTest` | 8 | 8 | 0 | 0 | 0 | KT-04 |
| `catalog/SupplierServiceTest` | 5 | 5 | 0 | 0 | 0 | KT-04 |
| `location/LocationServiceTest` | 9 | 9 | 0 | 0 | 0 | KT-05 |
| `inventory/WarehouseRulesTest` | 7 | 7 | 0 | 0 | 0 | KT-06 |
| `inbound/InboundOrderServiceTest` | 21 | 21 | 0 | 0 | 0 | KT-07–KT-10 |
| `inventory/InventoryServiceTest` | 6 | 6 | 0 | 0 | 0 | KT-12 |
| `inventory/StockTransferTest` | 6 | 6 | 0 | 0 | 0 | KT-13 |
| `inventory/StockAlertTest` | 6 | 6 | 0 | 0 | 0 | KT-14 |
| `inventory/ReportServiceTest` | 5 | 5 | 0 | 0 | 0 | KT-15 |
| `outbound/OutboundOrderServiceTest` | 17 | 17 | 0 | 0 | 0 | KT-17–KT-22 |
| `shipment/ShipmentServiceTest` | 11 | 11 | 0 | 0 | 0 | KT-24–KT-26 |
| **Cộng unit** | **127** | **127** | 0 | 0 | 0 | |
| `controller/WarehouseWorkflowTest` | 12 | lượt 1: 12 chạy, 12 bỏ qua; lượt 2 và 4: 1 (lỗi cấp lớp) | 0 | lượt 2, 4: 1 | lượt 1: 12 | KT-03, 04, 10, 11, 16, 18, 20, 23, 27 |

## 4. Lỗi phát hiện

| Mã | Mức | Trạng thái | Tóm tắt |
|---|---|---|---|
| BUG-02 | Chặn demo | Đã tái hiện; đã có cách chạy (đặt `SPRING_PROFILES_ACTIVE=dev`, lượt 4 nạp được context) | Không đặt profile `dev`: `FlywayException: Found non-empty schema(s) warehouse_test but no schema history table` |
| BUG-03 | Chặn demo | Mở — đã tái hiện (lượt 4) | `login("admin")` trong `@BeforeAll` trả 401. Nguyên nhân suy ra: `admin` trong dump giữ mật khẩu cũ, bootstrap không ghi đè tài khoản đã có. Chi tiết ở [`defect-log.md`](defect-log.md) |
| BUG-01 | Chặn demo | Nghi vấn — chưa kiểm chứng | Test gọi tài khoản/API không có trong mã. Lượt 4 dừng ở lần đăng nhập đầu tiên (`admin`), chưa tới `supplier`/`dispatcher` |

Chưa có lỗi nghiệp vụ nào được đo trong 127 unit test.

## 5. Kịch bản E2E chung (KT-30)

| Bước | Kỳ vọng thực/giữ/khả dụng | Đo được | Kết quả |
|---|---|---|---|
| 1. Nhập 10, xác nhận lặp | 10 / 0 / 10 | | Chưa chạy |
| 2. Duyệt xuất 4 | 10 / 4 / 6 | | Chưa chạy |
| 3. Hủy trước bàn giao | 10 / 0 / 10 | | Chưa chạy |
| 4. Đơn mới 4, bàn giao | 6 / 0 / 6 | | Chưa chạy |
| 5. Kiểm kê 5, điều chỉnh −1 | 5 / 0 / 5 | | Chặn: chưa có US19–US20 |
| Báo cáo cuối kỳ | 0 + 10 − 4 − 1 = 5 | | Chưa chạy |

## 6. Việc còn lại để đóng báo cáo

| Việc | Người |
|---|---|
| Đồng bộ mật khẩu `admin` trong schema thử với `WAREHOUSE_ADMIN_PASSWORD` (xem BUG-03), chạy lại `mvn clean verify` với profile `dev`; ghi Tests run/Failures/Errors/Skipped cho 12 ca; xác nhận hoặc bác bỏ BUG-01 | Việt Anh |
| Gọi API theo `test-scenarios.md` mục 3 trên ứng dụng chạy profile `dev`, chụp số thực/giữ/khả dụng | Việt Anh |
| Gửi Phương xác nhận SHA bàn giao (nay là `79b6300` hay SHA mới hơn); nếu SHA đổi, chạy lại | Phương |
| Kiểm kê/điều chỉnh | Mạnh, Thành |
| 16 ca UI | Hải Đăng |

## 7. Dòng gửi Phương

`US07–US09 | 8, 9 | Test Plan, kịch bản, dữ liệu, báo cáo, sổ lỗi, hồi quy | docs/test/*.md | KT-01…KT-30 | Unit 127/127 đạt; tích hợp 0/12 chạy được (BUG-02, BUG-03); E2E chưa chạy; kiểm kê chặn | docs/test/execution-report.md, evidence/79b6300 | 79b6300 | Nguyễn Hải Đăng | Xử lý BUG-03, chạy lại tích hợp, kiểm chứng BUG-01`
