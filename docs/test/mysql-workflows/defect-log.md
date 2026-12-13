# Sổ lỗi và khoảng trống kiểm thử

Người phụ trách: Nguyễn Việt Anh. Cập nhật mỗi khi có lượt chạy mới hoặc Đăng chuyển lỗi UI theo mẫu `ui/bug-handoff.md`.

Trạng thái: Nghi vấn (phát hiện khi đọc mã, chưa chạy) → Mở (đã tái hiện) → Đã sửa (có PR) → Đã kiểm tra lại. Nghi vấn không tính vào số lỗi đã đo.

## 1. Lỗi đã đo trên bản chạy

BUG-02 và BUG-03 (mục 2). Chưa có lỗi nghiệp vụ nào trong 127 unit test. Bộ UI và E2E chưa chạy. Khi có lỗi mới, dùng mẫu ở mục 4.

## 2. Lỗi đã tái hiện và nghi vấn

### BUG-01 — Test tích hợp lệch với API và tài khoản của mã hiện tại

| Trường | Nội dung |
|---|---|
| Trạng thái | Nghi vấn — chưa kiểm chứng. Lượt 4 (13/12) dừng ở `login("admin")` (BUG-03), trước khi tới `supplier`/`dispatcher`, nên chưa thấy được lỗi đăng nhập này hay thiếu API. Cần xử lý BUG-03 rồi chạy lại |
| Mức | Chặn demo (nếu xác nhận: cả 12 ca tích hợp không chạy được) |
| Mốc mã | `8662d2c` (SHA bàn giao: chưa chốt) |
| Ca liên quan | KT-03, 04, 10, 11, 16, 18, 20, 23, 27 (toàn bộ `WarehouseWorkflowTest`) |
| Bước tái hiện | 1. Dựng MySQL thử từ `backupdata.sql`. 2. Đặt `WAREHOUSE_MYSQL_TEST=true`, `WAREHOUSE_ADMIN_PASSWORD`, `DB_*`. 3. `mvn clean verify` trong `warehouse/` |
| Mong đợi | 12 ca chạy, kết quả đạt/thất bại theo nghiệp vụ |
| Thực tế dự đoán | `@BeforeAll signIn()` đăng nhập `supplier` và `dispatcher` (kỳ vọng 200). `AccountBootstrap` chỉ tạo `admin`, `manager`, `staff`, `customer`, `customer2`, `driver`; enum `Role` chỉ có ADMIN, MANAGER, STAFF, CUSTOMER, DRIVER. Lần đăng nhập đầu thất bại thì cả lớp lỗi |
| Chứng cứ khi đọc mã | `grep` trong `warehouse/src/main`: không có đường dẫn `cancel-request`, `issue-dispatch`, `reschedule`, `vehicles`, `/post`, `/accept`, `/delivery`, `/returns`. Không có `supplier`/`dispatcher` trong `backupdata.sql` hay bootstrap |
| API mà test gọi nhưng controller không có | `POST /inbound-orders/{id}/post`, `POST /inbound-orders/returns`, `POST /outbound-orders/{id}/cancel-request`, `POST /outbound-orders/{id}/issue-dispatch`, `GET/POST /shipments/vehicles`, `POST /shipments/{id}/assign`, `/accept`, `/reschedule`, `/delivery` |
| Hướng xử lý | Quyết định chung (Phương ghi người duyệt, ngày): A thu hẹp test cho khớp API hiện có; hoặc B khôi phục API vì kế hoạch/SRS yêu cầu. Việt Anh không sửa mã theo giới hạn của lượt này |
| Người nhận | Nguyễn Hữu Phương (quyết định phạm vi), Nguyễn Duy Hoàng, Chu Văn Hào, Kiều Tiến Mạnh (theo phần API) |
| Kiểm tra lại | |

### BUG-02 — Test tích hợp không nạp được context khi không đặt profile `dev`

| Trường | Nội dung |
|---|---|
| Trạng thái | Đã tái hiện (13/12/2026, SHA `79b6300`). Có cách chạy: đặt `SPRING_PROFILES_ACTIVE=dev`, lượt 4 nạp được context. Chỉ đóng khi README test ghi bắt buộc đặt profile |
| Mức | Chặn demo (cả 12 ca tích hợp không chạy) |
| Ca liên quan | Toàn bộ `WarehouseWorkflowTest` (KT-03, 04, 10, 11, 16, 18, 20, 23, 27) |
| Môi trường | JDK 17.0.2, Maven 3.9.16, MySQL 8.4.13 (Docker, cổng 3307), schema `warehouse_test` nạp từ `backupdata.sql` |
| Bước tái hiện | 1. Dựng schema thử từ dump. 2. Đặt `DB_*`, `WAREHOUSE_ADMIN_PASSWORD`, `WAREHOUSE_MYSQL_TEST=true`, không đặt `SPRING_PROFILES_ACTIVE`. 3. `mvn clean verify` trong `warehouse/` |
| Mong đợi | Test nạp context và chạy 12 ca |
| Thực tế | `Tests run: 128, Failures: 0, Errors: 1`, BUILD FAILURE. `WarehouseWorkflowTest » IllegalState Failed to load ApplicationContext` ← `FlywayException: Found non-empty schema(s) warehouse_test but no schema history table`. Log ghi profile `default` |
| Nguyên nhân (suy ra từ cấu hình) | `application.yml` bật Flyway, `application-dev.yml` tắt Flyway. Test không kích hoạt profile `dev` và dump không có bảng lịch sử Flyway |
| Hướng xử lý | Chạy lại với `SPRING_PROFILES_ACTIVE=dev` (không sửa mã); nếu muốn chạy không cần biến môi trường thì nhóm quyết định thêm cấu hình test — việc của người sửa mã. Hồng Anh ghi cách chạy vào README |
| Người nhận | Việt Anh (chạy lại), Hồng Anh (README), Phương (quyết định) |
| Kiểm tra lại | Chưa. Cần lượt `mvn clean verify` mới |

### BUG-03 — Test tích hợp không đăng nhập được `admin` (lượt chạy với profile `dev`)

| Trường | Nội dung |
|---|---|
| Trạng thái | Mở — đã tái hiện (13/12/2026 13:23, SHA `79b6300`) |
| Mức | Chặn demo (cả 12 ca tích hợp không được thực thi) |
| Môi trường | JDK 17.0.2, Maven 3.9.16, MySQL 8.4.13, schema `warehouse_test` nạp từ dump (`DATABASE()` = `warehouse_test`), `SPRING_PROFILES_ACTIVE=dev`, `WAREHOUSE_MYSQL_TEST=true`, `WAREHOUSE_ADMIN_PASSWORD=KhoTest2026` |
| Bước tái hiện | `mvn clean verify` trong `warehouse/` với các biến trên |
| Mong đợi | `@BeforeAll signIn()` đăng nhập đủ các tài khoản, rồi chạy 12 ca |
| Thực tế | `WarehouseWorkflowTest.signIn:59 → login:401`: `POST /auth/login` trả HTTP 401 `UNAUTHORIZED` (mong đợi 200). `Tests run: 128, Failures: 0, Errors: 1`, BUILD FAILURE. Dòng 59 là `admin = login("admin", 200)` theo mã tại mốc `8662d2c` (cần đối chiếu số dòng ở `79b6300`) |
| Nguyên nhân (suy ra, chưa xác nhận) | Dump đã có tài khoản `admin` với mật khẩu cũ. `AccountBootstrap.create` bỏ qua tài khoản đã tồn tại nên không đặt lại thành `WAREHOUSE_ADMIN_PASSWORD`; README dự án cũng ghi `admin` trong SQL giữ nguyên mật khẩu cũ. Test lại đăng nhập `admin` bằng `WAREHOUSE_ADMIN_PASSWORD` |
| Cách xác nhận, không sửa mã | Chỉ trên schema thử, sau khi ứng dụng đã tạo `manager` bằng mật khẩu test: `UPDATE users SET password_hash = (SELECT h FROM (SELECT password_hash AS h FROM users WHERE username='manager') t) WHERE username='admin';` rồi chạy lại `mvn clean verify`. Báo cáo phải ghi rõ schema thử đã được điều chỉnh bước này |
| Người nhận | Việt Anh (xác nhận), Phương/Hoàng (quyết định chỉnh test hay tài liệu chạy test; sửa mã ngoài phạm vi lượt này) |
| Kiểm tra lại | Chưa |

## 3. Khoảng trống kiểm thử (không phải lỗi, nhưng chưa có ca)

| Mã | Khoảng trống | Vì sao quan trọng | Đề xuất / người theo dõi |
|---|---|---|---|
| GAP-01 | Không có ca bàn giao lặp ở unit test (`ShipmentServiceTest` chỉ có `handoverDispatchesStock`, `handoverWithoutShipment`) | Kịch bản chung yêu cầu bàn giao không ghi trùng | Thêm ca sau khi xác nhận API; Hoàng/Hào. Trước mắt thử tay ở E2E bước 4 |
| GAP-02 | Duyệt đồng thời chỉ có ở test tích hợp (KT-20), không có unit | Nếu BUG-01 đúng thì đang không ca nào bắt overbooking | Chạy KT-20 thật trên MySQL; Việt Anh |
| GAP-03 | Hai lần xác nhận nhập đồng thời (đua) chưa có ca | Có thể ghi hai bút toán IN | Ca E2E thủ công hai request song song; Việt Anh |
| GAP-04 | Unit test chuyển ô dùng mock, chưa kiểm tổng tồn của lô trên MySQL | SRS yêu cầu tổng không đổi sau chuyển | KT-16 trên MySQL kiểm tổng; Thành đối soát |
| GAP-05 | Chưa có test kiểm kê/điều chỉnh (KT-28, KT-29) | US19–US20 là Must | Chặn; Mạnh, Thành |
| GAP-06 | SRS nêu 110 ca (48 chuẩn, 32 ngoại lệ, 16 biên, 8 phân quyền, 4 lặp, 2 đồng thời) trong Excel nhóm; Excel không đính kèm nên chưa đối chiếu từng mã TC | Truy vết SRS ↔ ca chưa đầy đủ | Phương gửi Excel hoặc bảng TC; Việt Anh bổ sung cột TC vào `test-scenarios.md` |

## 4. Mẫu ghi lỗi mới

| Trường | Nội dung |
|---|---|
| Mã | BUG-__ |
| Ca / Kịch bản | KT-__ / UI-__ |
| Mức | Chặn demo / Sai số tồn / Sai quyền / Chức năng-giao diện |
| SHA, ngày, môi trường | |
| Vai trò | |
| Bước tái hiện | |
| Mong đợi | |
| Thực tế | |
| Ảnh / log | `evidence/...` (đã che mật khẩu, token) |
| Người nhận | |
| PR sửa | |
| Kết quả kiểm tra lại | |
