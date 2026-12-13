# Test Plan

Người phụ trách: Nguyễn Việt Anh. Người kiểm tra chéo: Nguyễn Hải Đăng.
Mốc mã nguồn dùng để lập kế hoạch: `8662d2c`

## 1. Mục tiêu

1. Chứng minh các quy tắc làm thay đổi tồn kho đúng và không ghi trùng: nhập, giữ chỗ, hủy, bàn giao, chuyển ô, điều chỉnh.
2. Xác nhận các quy tắc đó chạy được trên MySQL thật, không chỉ trên mock của unit test.
3. Báo cáo trung thực: ca nào đã chạy, đạt hay không, ca nào chưa chạy được và vì sao.

## 2. Phạm vi

| Trong phạm vi | Ngoài phạm vi |
|---|---|
| Unit test service (Mockito) trong `warehouse/src/test` | Hiệu năng, tải lớn |
| Tích hợp HTTP + MySQL (`WarehouseWorkflowTest`) | Bảo mật xâm nhập (pentest) |
| Quy tắc tồn: thực, giữ, khả dụng, lô, ô, lịch sử biến động | Kiểm thử giao diện từng màn hình — thuộc Đăng (`docs/test/ui/`) |
| Kiểm kê và duyệt điều chỉnh (US19–US20) — chặn, xem mục 9 | Triển khai demo, sao lưu/khôi phục — thuộc Hồng Anh (`docs/deploy/`) |
| Hồi quy sau sửa lỗi | Tương thích trình duyệt cũ |

## 3. Cách chia loại kiểm thử

| Loại | Công cụ | Cần MySQL | Nguồn ca | Số ca khai báo trong mã |
|---|---|---|---|---|
| Unit | JUnit 5, Mockito, AssertJ, `mvn test` | Không | 14 lớp test trong `warehouse/src/test` | 127 |
| Tích hợp | `@SpringBootTest` + MockMvc + MySQL, `WAREHOUSE_MYSQL_TEST=true` | Có, CSDL riêng | `WarehouseWorkflowTest` | 12 |
| UI | Trình duyệt, làm tay | Có (bản chạy) | `docs/test/ui/cases.md` (Đăng) | 16 |
| Kịch bản đầu-cuối | Gọi API theo bảng 5 bước của nhóm | Có, CSDL riêng | `test-scenarios.md`, mục E2E | 1 kịch bản, 5 bước |
| Hồi quy | Chạy lại tập chọn trước | Tùy ca | `regression-checklist.md` | xem file |

Quy ước: 127 + 12 = 139 phương thức test, khớp số đếm trong file phân công (127 unit, 12 integration). Đây là số khai báo, không phải số đã chạy.

## 4. Môi trường

| Hạng mục | Giá trị |
|---|---|
| JDK / Build | Java 17, Maven 3.8+ |
| CSDL kiểm thử | MySQL 8.4, một server/schema chỉ dùng để thử, ví dụ `warehouse_test`. Không dùng schema đang chạy demo hay dữ liệu máy cá nhân |
| Nạp dữ liệu | `backupdata.sql` vào schema thử (file có lệnh xóa bảng — tuyệt đối không nạp vào CSDL đang dùng) |
| Biến môi trường tích hợp | `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`, `WAREHOUSE_ADMIN_PASSWORD` (≥ 8 ký tự), `WAREHOUSE_MYSQL_TEST=true` |
| Profile | Bắt buộc đặt `SPRING_PROFILES_ACTIVE=dev`** khi chạy test tích hợp (khớp Compose; tắt Flyway). Không đặt thì context lỗi — BUG-02, đã tái hiện ngày 13/12. Tài khoản `admin`: dump đã có `admin` mật khẩu cũ nên test đăng nhập bằng `WAREHOUSE_ADMIN_PASSWORD` bị 401 (BUG-03); cần đồng bộ mật khẩu trong schema thử (xem `defect-log.md`) |
| Thời gian | Test dùng `AdjustableClock` (ngày cố định 21/11/2026), không phụ thuộc giờ máy |

**Bước xác minh đích kết nối (bắt buộc trước khi bật `WAREHOUSE_MYSQL_TEST=true`):** chạy `SELECT @@hostname, @@port, DATABASE();` bằng đúng tài khoản sẽ dùng cho test. Ghi kết quả vào báo cáo thực thi. Nếu tên schema không phải schema thử, dừng.

**Dữ liệu còn lại sau mỗi lần chạy:** mỗi ca tích hợp tạo SKU `IT-…`, ô, tài khoản mới và không dọn. Vì vậy sau mỗi lần chạy phải dựng lại schema thử từ dump trước khi chạy lần kế tiếp, nếu không số liệu báo cáo có thể lẫn.

## 5. Người thực hiện

| Việc | Người làm | Người kiểm tra chéo |
|---|---|---|
| Test Plan, kịch bản, dữ liệu, báo cáo, sổ lỗi | Nguyễn Việt Anh | Nguyễn Hải Đăng |
| Chạy unit + tích hợp MySQL, tổng hợp Surefire | Nguyễn Việt Anh | Nguyễn Hải Đăng |
| Ca UI và hồi quy UI | Nguyễn Hải Đăng | Chu Văn Hào |
| Ca kiểm kê/điều chỉnh trên MySQL | Việt Anh phối hợp Kiều Tiến Mạnh | — |
| Dựng schema thử sạch | Nguyễn Hồng Anh / Nguyễn Xuân Thành | Việt Anh |
| Tổng hợp tỷ lệ sprint, truy vết | Nguyễn Hữu Phương | — |

## 6. Tiêu chí bắt đầu và kết thúc

**Bắt đầu chạy bản chính thức khi:**
- Phương đã công bố một SHA ứng viên và mọi người đã dừng merge vào SHA đó.
- Schema thử dựng lại từ dump sạch, đã xác minh đích kết nối.
- `mvn clean verify` biên dịch được (không lỗi compile).

**Kết thúc khi:**
- Đã chạy toàn bộ ca khai báo hoặc mỗi ca chưa chạy có lý do và người theo dõi.
- Không còn lỗi mức Chặn demo hoặc Sai số tồn ở trạng thái mở. Lỗi còn lại được ghi trong `defect-log.md` kèm người xử lý.
- Ca đã sửa lỗi đã chạy lại và ghi kết quả kiểm tra lại.
- Số liệu trong `execution-report.md` khớp số đếm Surefire của SHA đó.

**Dừng tạm khi:** không kết nối được MySQL thử; test hàng loạt lỗi vì cùng một nguyên nhân môi trường (ghi một lỗi gốc, không ghi từng ca).

## 7. Phân loại và xử lý lỗi

| Mức | Định nghĩa | Ví dụ | Hạn xử lý |
|---|---|---|---|
| Chặn demo | Không chạy được luồng chính hoặc cả bộ test sập | Đăng nhập tài khoản mẫu thất bại, `@BeforeAll` lỗi | Trước khi quay video |
| Sai số tồn | Tồn thực/giữ/khả dụng lệch phép tính, ghi trùng, hoặc vượt tồn | Duyệt hai lần giữ hai lần | Trước khi chốt SHA |
| Sai quyền | Vai trò làm được thao tác không thuộc quyền, hoặc xem dữ liệu người khác | Khách xem đơn khách khác | Trước khi chốt SHA |
| Chức năng/giao diện | Sai thông báo, sai trạng thái, hiển thị | Thông báo lỗi không đúng | Khi còn thời gian |

Một lỗi gồm: mã `BUG-xx`, ca, SHA, môi trường, bước tái hiện, mong đợi/thực tế, mức, người nhận, PR sửa, kết quả kiểm tra lại. Lỗi chỉ phát hiện qua đọc mã, chưa chạy, ghi trạng thái Nghi vấn và không tính vào số lỗi đã đo.

## 8. Chiến lược dữ liệu

Chi tiết ở [`test-data.md`](test-data.md). Nguyên tắc: mỗi ca ghi tồn dùng SKU mới, tồn đầu 0, tạo qua API bằng tài khoản vai trò thật; chỉ dùng dữ liệu dump cho ca đọc (lọc, tra cứu). Có bộ dữ liệu cho lô có hạn, lô không hạn, ô khóa, hai đơn cạnh tranh và số đếm lệch.

## 9. Rủi ro đã biết

| Mã | Rủi ro | Tác động | Xử lý |
|---|---|---|---|
| R-01 | `WarehouseWorkflowTest` gọi tài khoản `supplier`, `dispatcher` và các API (`/post`, `/returns`, `cancel-request`, `issue-dispatch`, `vehicles`, `assign`, `accept`, `delivery`, `reschedule`) không có trong mã hiện tại | Cả 12 ca tích hợp có thể lỗi ngay ở `@BeforeAll` | Xem BUG-01 trong `defect-log.md`. Cần chạy thật để xác nhận, rồi thống nhất với Hoàng/Mạnh/Phương: cập nhật test theo API hiện có hay khôi phục API |
| R-02 | US19–US20 chưa có controller, service, bảng kiểm kê (đã gỡ ở `8662d2c`) | Không kiểm thử được kiểm kê, bước 5 của kịch bản chung bị chặn | Giữ trạng thái Chặn. Chạy lại khi Mạnh và Thành bàn giao |
| R-03 | Unit test dùng mock nên không phát hiện lỗi khóa, giao dịch, đồng thời | Có thể bỏ sót lỗi chỉ xuất hiện trên MySQL | Ca tích hợp và E2E bù phần này |
| R-04 | Test tích hợp bị bỏ qua (skipped) khi thiếu `WAREHOUSE_MYSQL_TEST=true` mà vẫn báo BUILD SUCCESS | Báo cáo "đạt" giả | Luôn đọc Surefire và ghi số skipped |
| R-05 | Quy tắc nhập kho: SRS (mục 4.1, TC-03.1.1.1a) yêu cầu tồn chưa đổi sau khi quản lý duyệt; mã hiện ghi tồn ở bước xác nhận (`confirmPostsStock`) | Kết quả kiểm thử phụ thuộc quyết định nhóm | Kịch bản chung dùng hành vi hiện tại (ghi tại xác nhận). Phương ghi quyết định chính thức |
| R-06 | Hạn 13/12/2026 là ngày kết thúc đề xuất của kế hoạch | Ít thời gian chạy lại sau sửa lỗi | Ưu tiên các ca trong `regression-checklist.md` |

## 10. Sản phẩm bàn giao

| File | Nội dung |
|---|---|
| [`README.md`](README.md) | Mục lục |
| [`test-plan.md`](test-plan.md) | File này |
| [`test-scenarios.md`](test-scenarios.md) | Kịch bản gắn US và test cụ thể, kịch bản E2E |
| [`test-data.md`](test-data.md) | Bộ dữ liệu |
| [`execution-report.md`](execution-report.md) | Báo cáo thực thi (số liệu theo SHA) |
| [`defect-log.md`](defect-log.md) | Sổ lỗi và khoảng trống kiểm thử |
| [`regression-checklist.md`](regression-checklist.md) | Ca chạy lại trên bản cuối |
