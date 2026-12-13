# Hướng dẫn triển khai CNPMproject

Nguyễn Hữu Phương soạn ngày 13/12/2026 theo snapshot `43a1bc4`. [Biên bản](verification.md) ghi phạm vi xác minh. Các lệnh dưới đây là hướng dẫn vận hành, không tự thay đổi cấu hình đang dùng.

## Điều kiện và phiên bản

| Thành phần | Cấu hình đã commit |
|---|---|
| Docker | Docker Engine hoặc Docker Desktop ở chế độ Linux containers, Compose v2 |
| Build | Maven 3.9, Eclipse Temurin Java 17 trong build image |
| Ứng dụng | Spring Boot 3.5.16, Java 17, giao diện HTML/CSS/JS cùng ứng dụng |
| Database | MySQL image 8.4, 13 bảng nghiệp vụ và 1 view từ backupdata.sql |
| HTTP | Host 127.0.0.1, cổng 8090 mặc định, container app cổng 8090 |
| Kết nối DB | app kết nối mysql cổng 3306 trong mạng Compose |
| Dữ liệu | Named volume mysql_data tại /var/lib/mysql |

Máy chạy Compose không cần cài Java, Maven hoặc MySQL riêng. Lần build đầu cần kết nối tải image và dependency. Port 3306 của MySQL container không được publish ra host.

## Lấy và khởi động bản sạch

Clone vào thư mục mới để tránh mang theo cấu hình hoặc thay đổi cục bộ từ một máy khác.

```powershell
git clone https://github.com/ManhCR7J97Vrus/CNPMproject.git
Set-Location CNPMproject
git rev-parse HEAD
docker compose version
docker compose up --build -d
docker compose ps
```

Nhóm cần ghi SHA thực tế trước khi nghiệm thu. Hồ sơ này kiểm tra snapshot `43a1bc4`, các commit sau đó có thể thay đổi môi trường. Dockerfile đóng gói với `-DskipTests` nên build thành công chưa chứng minh kiểm thử đã chạy.

Ứng dụng đợi healthcheck MySQL truy vấn được shipments.driver_user_id, supplier_products và users. MySQL chỉ tự nạp dump khi thư mục dữ liệu rỗng. Profile dev tắt Flyway và đặt Hibernate ddl-auto bằng none.

Sau khi app khởi động, mở http://localhost:8090 và kiểm tra HTTP cùng đăng nhập.

```powershell
Invoke-RestMethod http://localhost:8090/api/v1/health
docker compose logs --tail=100 app
```

Endpoint health hiện trả trạng thái UP cố định từ Controller. Cần kiểm tra thêm đăng nhập và một API đọc dữ liệu để xác nhận kết nối DB.

## Cấu hình trước lần chạy đầu

Sao chép .env.example thành .env trong môi trường triển khai nếu cần giá trị riêng. Giữ file này ngoài Git. Trong phạm vi nhiệm vụ tài liệu, AI không tự tạo hoặc sửa file cấu hình.

| Biến | Ý nghĩa và lưu ý |
|---|---|
| APP_BIND_ADDRESS | 127.0.0.1 mặc định, chỉ máy host truy cập |
| APP_PORT | 8090 mặc định, đổi nếu đang bận |
| WAREHOUSE_DB_NAME | Tên schema, mặc định warehouse_db |
| WAREHOUSE_DB_USER | Tài khoản ứng dụng, mặc định warehouse |
| WAREHOUSE_DB_PASSWORD | Mật khẩu DB khi tạo volume |
| WAREHOUSE_ADMIN_PASSWORD | Mật khẩu dùng khi tạo tài khoản còn thiếu, tối thiểu 8 ký tự và tối đa 72 byte UTF-8 |
| WAREHOUSE_DEMO | true tạo thêm tài khoản mẫu theo vai trò |
| JWT_EXPIRATION_SECONDS | Thời hạn token, mặc định 3600 giây |

Đổi mật khẩu trong cấu hình không đổi mật khẩu tài khoản đã tồn tại trong DB. Đổi tên schema hoặc tài khoản DB trên volume có dữ liệu cũng không tự di chuyển dữ liệu hoặc cập nhật quyền.

Compose hiện chưa truyền JWT_SECRET vào environment của app. Vì vậy chỉ thêm biến này vào .env chưa đảm bảo app nhận được. Profile dev sinh khóa JWT mới khi khởi động nếu app chưa nhận JWT_SECRET, người dùng cần đăng nhập lại. Việc giữ khóa ổn định cần thay đổi cấu hình được nhóm cho phép trong một nhiệm vụ khác.

## Tài khoản và nghiệm thu cơ bản

AccountBootstrap tạo demo_admin với quyền ADMIN nếu chưa tồn tại. Khi WAREHOUSE_DEMO=true, chương trình còn tạo manager, staff, customer, customer2 và driver nếu thiếu. Tài khoản đã có giữ nguyên mật khẩu. Tham khảo [README gốc](../../../README.md) cho dữ liệu chạy thử hiện tại, mật khẩu của môi trường nhóm cần được cấp riêng.

| Vai trò | Kiểm tra đề xuất |
|---|---|
| ADMIN | Đăng nhập và mở danh sách người dùng |
| MANAGER | Đọc tồn kho và báo cáo nhập–xuất–tồn |
| STAFF | Đọc tồn kho, không được gọi báo cáo chỉ dành cho quản lý |
| CUSTOMER | Chỉ xem các đơn thuộc khách đang đăng nhập |
| DRIVER | Chỉ xem các chuyến được giao |

Không kết luận mọi điều kiện phân quyền đã đạt chỉ từ đăng nhập. Việt Anh và Đăng cần đối chiếu kết quả API và giao diện theo các ca của nhóm.

## Dừng và khởi động lại

```powershell
docker compose stop
docker compose start
docker compose ps
```

`docker compose down` gỡ container và mạng nhưng giữ named volume. Các lần chạy tiếp dùng lại dữ liệu đã có. Đường dẫn MySQL 3306 trong container độc lập với dịch vụ MySQL80 của Windows.

## Sự cố thường gặp

| Hiện tượng | Kiểm tra |
|---|---|
| Không kết nối Docker daemon | Docker Desktop đã mở và dùng Linux containers |
| Trùng cổng HTTP | APP_PORT và tiến trình đang giữ cổng host |
| MySQL unhealthy | Log mysql, schema được nạp, quyền DB và volume cũ |
| App chưa nhận kết nối | Log app, MySQL healthy, thời gian chờ khởi động Java |
| Đăng nhập thất bại sau đổi cấu hình | Tài khoản có sẵn không được đổi mật khẩu bởi AccountBootstrap |
| Token hết hiệu lực sau restart | Đăng nhập lại, đối chiếu cấu hình khóa JWT được app nhận |
| Hướng dẫn kiểm kê khác schema đang chạy | Tài liệu thiết kế của Thành có 2 bảng đề xuất, snapshot đang triển khai vẫn có 13 bảng |
| localhost không mở được trên máy người chấm | Cần môi trường chia sẻ và URL đã cấp, localhost phụ thuộc máy đang mở trình duyệt |

## Demo bên ngoài

Chưa có URL demo và danh sách tài khoản dành cho người chấm được xác nhận trong hồ sơ này. Người quản lý môi trường cần cung cấp địa chỉ, phạm vi người truy cập và cách cấp tài khoản. Sau đó mở từ thiết bị khác, kiểm tra đăng nhập và API nghiệp vụ, ghi SHA và thời điểm. Giới hạn nhiệm vụ hiện tại yêu cầu hỏi người dùng trước khi triển khai demo.
