# Kho trung chuyển

Ứng dụng Java 17, Spring Boot 3, MySQL và giao diện HTML/CSS/JavaScript cho các use case trong `dac_ta_use_case.md`. Backend đăng nhập bằng tài khoản trong `users`, phát JWT, kiểm tra quyền ở API và sử dụng schema trong `backupdata.sql` cùng bản nâng cấp `sql/upgrade-business-rules.sql`.

## Chạy với database hiện có

Nạp `backupdata.sql` vào MySQL, sau đó chạy `sql/upgrade-business-rules.sql` trên cùng database trước khi chạy phiên bản này. Script nâng cấp thêm quan hệ nhà cung cấp–SKU và tài khoản tài xế, đồng thời chuyển dữ liệu mẫu sang quan hệ mới. Có thể chạy lại script mà không xóa dữ liệu hiện có. Quản lý chỉnh danh sách nhà cung cấp tại màn hình sửa SKU. Sau đó mở PowerShell trong `warehouse/`:

```powershell
$env:DB_HOST = 'localhost'
$env:DB_PORT = '3306'
$env:DB_NAME = 'warehouse_db'
$env:DB_USER = 'root'
$env:DB_PASSWORD = '<mật khẩu MySQL>'
$jwtBytes = New-Object byte[] 32
$rng = [Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($jwtBytes)
$rng.Dispose()
$env:JWT_SECRET = [Convert]::ToBase64String($jwtBytes)
mvn spring-boot:run
```

`spring-boot:run` dùng profile `dev`. Profile này tắt Flyway và tạo/kiểm tra schema của Hibernate, nên ứng dụng không tạo thêm bảng/cột hoặc bảng metadata khi khởi động. Địa chỉ mặc định là [http://localhost:8090](http://localhost:8090).

## Chạy ngoại tuyến trên máy đã thiết lập

Nhấp đúp `Chay-du-an.cmd` ở thư mục gốc dự án. File này gọi `warehouse/run-local.ps1`, khởi động MySQL cục bộ tại `127.0.0.1:33306`, chạy JAR đã đóng gói trên cổng `8090` và mở trình duyệt. Các dịch vụ chạy nền sau khi cửa sổ lệnh đóng. Nếu dịch vụ đang chạy, script sử dụng lại dịch vụ đó.

Giữ nguyên `warehouse/target/warehouse-postgresql.jar` và toàn bộ `warehouse/.warehouse-local/` vì đây là bản ứng dụng, dữ liệu và thông tin kết nối của máy hiện tại. Script dùng MySQL đã thiết lập trong thư mục này. Khi chỉ mở lại ứng dụng, quá trình chạy sử dụng các tài nguyên trên máy và hoạt động khi mất Internet. Sau khi sửa mã nguồn, cần đóng gói JAR mới trước lần chạy tiếp theo. Đường dẫn Java và MySQL có thể truyền bằng tham số `-Java`, `-MySqlBin` của script nếu thay đổi vị trí cài đặt.

## Use case đã được nối với database

- **UC01**: Đăng nhập kiểm tra BCrypt và phát JWT; đăng xuất xóa phiên trong trình duyệt.
- **UC02–UC06**: Quản lý người dùng, SKU, nhà cung cấp, vị trí; tra cứu lô và tồn kho. Xóa tài khoản là ngừng hoạt động để không phá khóa ngoại.
- **UC07–UC09**: Tạo phiếu nhập, nhập số nhận/tình trạng/lô/vị trí, quản lý xác nhận. Việc tạo batch, cộng tồn, ghi `IN` và đổi trạng thái nằm trong một transaction.
- **UC10–UC14**: Khách tạo và theo dõi đơn; quản lý xem hàng chờ, gợi ý FEFO/FIFO, duyệt giữ tồn; nhân viên ghi số lấy và đóng gói. Quyền khách hàng được lọc theo tài khoản ở backend.
- **UC15–UC16**: Quản lý tạo chuyến cho đơn đã đóng gói; nhân viên bàn giao và hệ thống giải phóng giữ, trừ tồn, ghi `OUT` và cập nhật shipment/đơn trong một transaction.
- **UC18**: Quản lý hủy đơn trước bàn giao, bắt buộc lý do và trả đúng phần giữ chỗ của đơn.
- **UC21**: Chuyển lô giữa các vị trí thường, kiểm tra khóa vị trí và điều kiện bảo quản, ghi `TRANSFER`.
- **UC22–UC24**: Cảnh báo tồn thấp/lô gần hết hạn, dashboard và báo cáo nhập–xuất–tồn (JSON/CSV), truy vết lịch sử lô.

## Giới hạn do cấu trúc dump

Các giới hạn dưới đây cần thêm cột/bảng vào database mới có thể hoàn tất tương ứng. API không giả vờ lưu dữ liệu tạm trong bộ nhớ.

- **UC15–UC17**: Sau nâng cấp, `shipments.driver_user_id` liên kết tới tài khoản tài xế. Script chuyển khóa username cũ và gán rõ tài xế cho 10 chuyến mẫu. Chuyến cũ chưa xác định được tài khoản vẫn hiện với nhân viên/quản lý để xử lý dữ liệu. Tài xế xem chuyến được giao; thao tác nhận/giao hàng vẫn cần thêm cột kết quả/lý do theo dõi.
- **UC18 một phần**: hủy đơn hoạt động. Nhận trễ/từ chối cần lưu lý do và luồng phân công lại; schema hiện tại chưa lưu lý do và các bước phản hồi của tài xế.
- **UC19–UC20 chưa hỗ trợ**: dump không có bảng `stocktakes`/`stocktake_items` để lưu phiên kiểm kê, số đếm và bước duyệt điều chỉnh.
- **UC21 không bao gồm cách ly**: bảng `locations` không có cờ khu cách ly hoặc mã kệ. Chỉ có thể chuyển đến vị trí đang hoạt động, không khóa và khớp điều kiện bảo quản.
- `products` không có `unit_price`; đơn xuất ghi `outbound_items.unit_price = NULL` vì cột này cho phép NULL. Thông tin người nhận của đơn cũng không có cột ở `outbound_orders`; người nhận chỉ lưu khi bàn giao shipment.
- Đơn chỉ lưu trạng thái hiện tại; dump không có bảng sự kiện đơn hàng để lưu lịch sử từng bước.
- Số nhận hàng dùng số nguyên INT. `qtyAccepted` được suy ra từ `condition` (GOOD nhận đủ, DAMAGED/SUSPECT nhận 0); lý do chênh lệch lưu trong `inbound_items.note`.
- Các luồng phiếu hoàn, yêu cầu hỗ trợ, quản lý xe, profile bảo quản riêng và thứ tự ưu tiên tùy chỉnh cần dữ liệu không có trong dump nên không được bật.

Trong profile `dev`, các endpoint kiểm kê, hỗ trợ, storage profile và thứ tự ưu tiên trả HTTP 501 kèm thông báo schema. Các thao tác không thể phân quyền an toàn cho tài xế cũng trả lỗi rõ ràng. Vai trò được lưu trong dump chỉ gồm `ADMIN`, `MANAGER`, `STAFF`, `CUSTOMER`, `DRIVER`.

## API chính

- `/api/v1/auth/login`, `/api/v1/users`
- `/api/v1/products`, `/api/v1/suppliers`, `/api/v1/locations`
- `/api/v1/batches`, `/api/v1/inventory`, `/api/v1/movements`
- `/api/v1/inbound-orders` (`receive`, `confirm`)
- `/api/v1/outbound-orders` (`suggestions`, `approve`, `pick`, `pack`, `handover`, `cancel`)
- `/api/v1/shipments`, `/api/v1/alerts`, `/api/v1/dashboard/summary`, `/api/v1/reports/stock-summary`

API cần `Authorization: Bearer <JWT>`, trừ `/api/v1/health` và `/api/v1/auth/login`. Mật khẩu mẫu/tài khoản lấy theo dữ liệu người dùng đã nạp trong database.
