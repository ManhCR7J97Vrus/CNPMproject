# Biên bản xác minh triển khai

Nguyễn Hữu Phương phụ trách theo yêu cầu người dùng. Ngày thực hiện 13/12/2026, múi giờ Asia/Saigon. Phạm vi xuất bản gồm Markdown và ảnh. Không sửa mã nguồn, SQL hoặc cấu hình.

## Mốc và phương pháp

Dùng snapshot Git `43a1bc4` để đọc README, Dockerfile, compose.yaml, application.yml, application-dev.yml, SecurityConfig, AccountBootstrap và WebConfig. Mã chưa commit ở working directory được giữ nguyên.

Người dùng cho phép kiểm tra cài mới rồi dọn môi trường. Build context được lấy trực tiếp từ `git archive 43a1bc4:warehouse` trong bộ nhớ, tránh đưa code chưa commit vào image. Cấu hình Compose lấy từ cùng snapshot, dùng image vừa build và cổng 18117. Dump được so với nội dung Git sau khi chuẩn hóa CRLF/LF và mount chỉ đọc.

Project thử `phuong19deploy-check1213` dùng mạng và volume mới riêng. Mật khẩu được sinh riêng trong tiến trình thử và không lưu vào tài liệu. Chỉ kiểm tra cài mới, không thử sao lưu hoặc khôi phục.

## Kết quả thực thi

| Hạng mục | Kết quả |
|---|---|
| Build | Thành công từ snapshot Git với Java 17 |
| Docker Compose | MySQL đạt healthcheck, app khởi động |
| HTTP | Trang gốc và module JavaScript trả 200, health trả UP |
| Database | MySQL 8.4.13, 13 bảng nghiệp vụ, 1 view |
| Số dư mẫu | Tồn thực 2.894, giữ chỗ 270 |
| Đăng nhập | demo_admin, manager, staff, customer và driver trả đúng 5 vai trò |
| API dữ liệu | manager đọc summary với tồn 2.894 và giữ chỗ 270 |
| Dọn môi trường | Đã gỡ container, network, volume và image tạm vừa tạo |

[Kết quả cài mới](fresh-install-evidence.md) ghi các điểm kiểm tra từ lần chạy. Build dùng Dockerfile với tùy chọn skipTests. Đợt này kiểm tra khởi động và đăng nhập, chưa chạy toàn bộ bộ test nghiệp vụ hoặc ma trận phân quyền.

## Đối chiếu cấu hình

| Kết luận | Bằng chứng ở snapshot |
|---|---|
| Frontend phục vụ cùng backend | Thư mục static và tài nguyên được đóng gói trong JAR |
| app giao tiếp mysql trong mạng Compose | DB_HOST=mysql, DB_PORT=3306, không publish MySQL host port |
| App chỉ mở ở host loopback mặc định | APP_BIND_ADDRESS mặc định 127.0.0.1 |
| Dữ liệu lưu qua lần khởi động | Named volume mysql_data gắn /var/lib/mysql |
| Dump tự nạp ở lần đầu | Mount vào docker-entrypoint-initdb.d, dùng image MySQL |
| Không tự nâng schema ở profile dev | Flyway false, Hibernate ddl-auto none |
| Mật khẩu cũ được giữ | AccountBootstrap chỉ tạo username còn thiếu |
| JWT_SECRET trong .env chưa được nối tới app | Compose không truyền biến này vào app environment |
| Chưa có CI trong snapshot | Không thấy workflow được theo dõi trong .github |
| Chưa có URL demo ngoài máy | Chưa có địa chỉ và quyền truy cập được xác nhận |

## Công việc chưa kiểm chứng

- Sao lưu và khôi phục theo [quy trình đề xuất](backup-restore.md). Người dùng chỉ cho phép thử cài mới.
- Đăng nhập lại sau restart, hành vi của volume cũ và nâng cấp schema.
- Truy cập từ thiết bị bên ngoài, URL demo và tài khoản người chấm.
- Phân quyền toàn bộ nghiệp vụ và phối hợp kiểm kê với giao nhận.
- Xác nhận chéo cùng Việt Anh, Thành hoặc thành viên phụ trách môi trường chung.

Hồ sơ được ghi tên Nguyễn Hữu Phương theo yêu cầu hiện tại. Các công việc chờ thành viên khác chưa được đánh dấu hoàn thành.
