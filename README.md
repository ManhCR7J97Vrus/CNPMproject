# 📦 Hệ thống Quản lý Kho Tập trung

> Đồ án môn Công nghệ phần mềm (CNPM) — MVP hệ thống quản lý kho tập trung: quản lý sản phẩm, nhà cung cấp, vị trí kho, nhập – xuất – tồn và theo dõi biến động hàng hóa.

## 📑 Mục lục

- [Giới thiệu](#-giới-thiệu)
- [Tính năng chính](#-tính-năng-chính)
- [Công nghệ sử dụng](#-công-nghệ-sử-dụng)
- [Kiến trúc](#-kiến-trúc)
- [Cơ sở dữ liệu](#-cơ-sở-dữ-liệu)
- [Cấu trúc thư mục](#-cấu-trúc-thư-mục)
- [Cài đặt & chạy dự án](#-cài-đặt--chạy-dự-án)

## 🎯 Giới thiệu

Hệ thống giúp doanh nghiệp quản lý kho hàng tập trung, số hóa toàn bộ quy trình từ nhập kho, lưu kho đến xuất kho, thay thế việc theo dõi thủ công bằng sổ sách/bảng tính. Dự án được xây dựng theo mô hình Agile (Scrum) gồm 3 sprint.

## ✨ Tính năng chính

| Nhóm chức năng | Mô tả |
|---|---|
| **Quản lý người dùng** | Đăng nhập, phân quyền theo vai trò |
| **Danh mục** | Quản lý sản phẩm, nhà cung cấp, vị trí kho |
| **Nhập kho** | Tạo phiếu nhập → Nhận hàng/kiểm đếm → Xác nhận nhập kho |
| **Xuất kho** | Tạo phiếu xuất, theo dõi vận chuyển (shipment) |
| **Tồn kho** | Theo dõi tồn theo sản phẩm, lô hàng (batch) và vị trí |
| **Lịch sử biến động** | Ghi lại mọi thay đổi tồn kho (inventory movements) |
| **Báo cáo** | Thống kê nhập – xuất – tồn |

## 🛠 Công nghệ sử dụng

- **Backend:** Java, Spring Boot
- **Cơ sở dữ liệu:** MySQL
- **Frontend:** HTML, CSS, JavaScript thuần
- **Build tool:** Maven
- **Quản lý mã nguồn:** Git, GitHub

## 🏗 Kiến trúc

Backend theo mô hình phân tầng:

```
Client (HTML/CSS/JS)
        │  HTTP / REST
        ▼
   Controller   ← nhận request, trả response
        │
        ▼
    Service     ← xử lý nghiệp vụ
        │
        ▼
   Repository   ← truy cập dữ liệu (Spring Data JPA)
        │
        ▼
     MySQL
```

## 🗄 Cơ sở dữ liệu

Hệ thống dùng 13 bảng chính.

`users` · `suppliers` · `supplier_products` · `products` · `locations` · `batches` · `inventory` · `inbound_orders` · `inbound_items` · `outbound_orders` · `outbound_items` · `shipments` · `inventory_movements`

## 📁 Cấu trúc thư mục

```text
CNPMproject/
├── backupdata.sql                 # Database MySQL mẫu
├── compose.yaml                   # Chạy Compose từ thư mục gốc
├── .env.example                   # Cấu hình tùy chọn
├── README.md
└── warehouse/
    ├── Dockerfile
    ├── pom.xml                    # Maven, Java 17
    └── src/
        ├── main/java/com/warehouse/
        ├── main/resources/
        │   ├── application.yml
        │   ├── application-dev.yml
        │   └── static/            # HTML, CSS, JavaScript
        └── test/java/com/warehouse/
```

## 🚀 Cài đặt & chạy dự án

### Chạy bằng Docker Compose

Cần Docker đang chạy ở chế độ Linux containers, Docker Compose v2 và kết nối Internet cho lần build đầu. Docker sẽ tải Java 17, Maven và MySQL 8.4. Giao diện chạy cùng Spring Boot.

Nếu đã có mã nguồn, mở terminal ở thư mục chứa `compose.yaml`. Nếu chưa có, clone nhánh chứa bản sửa rồi chuyển vào thư mục dự án.

```sh
docker compose up --build
```

Đợi Spring Boot khởi động xong, rồi mở **[http://localhost:8090](http://localhost:8090)**. Kiểm tra [trạng thái API](http://localhost:8090/api/v1/health) nếu trang chưa mở được. MySQL chỉ phục vụ các container trong mạng Compose nên bạn có thể giữ MySQL riêng đang chạy trên máy.

### Tài khoản dùng thử

| Vai trò | Tên đăng nhập | Mật khẩu mặc định |
|---|---|---|
| Quản trị | `demo_admin` | `KhoDemo2026` |
| Quản lý kho | `manager` | `KhoDemo2026` |
| Nhân viên | `staff` | `KhoDemo2026` |
| Khách hàng | `customer`, `customer2` | `KhoDemo2026` |
| Tài xế | `driver` | `KhoDemo2026` |

Dùng `manager` để xem hàng hóa và thử nghiệp vụ kho. Ứng dụng chỉ tạo tài khoản còn thiếu. Tài khoản `admin` có sẵn trong file SQL giữ nguyên mật khẩu cũ.

**Bản này dành cho chạy thử trong môi trường riêng tư.** Mật khẩu mẫu công khai. Không dùng với dữ liệu thật hoặc mở trực tiếp ra Internet.

### Đổi cổng và mật khẩu

Không bắt buộc tạo file cấu hình. Nếu cần, sao chép [.env.example](.env.example) thành `.env` cạnh `compose.yaml` trước lần chạy đầu. File `.env` được Git bỏ qua.

- Đặt `APP_PORT=8091` nếu cổng 8090 đã bận, sau đó chạy lại Compose và mở http://localhost:8091.
- Đặt `WAREHOUSE_ADMIN_PASSWORD` để chọn mật khẩu cho các tài khoản mới. Đặt `WAREHOUSE_DEMO=false` để chỉ tạo `demo_admin` ngoài dữ liệu trong dump. Đổi cấu hình không đổi mật khẩu hay xóa tài khoản đã tạo.
- Chọn `WAREHOUSE_DB_NAME`, `WAREHOUSE_DB_USER` và `WAREHOUSE_DB_PASSWORD` trước khi tạo volume. MySQL không tự cập nhật thông tin đăng nhập trên volume cũ.
- Mặc định profile `dev` sinh khóa JWT mới mỗi lần khởi động ứng dụng. Đăng nhập lại sau khi khởi động, hoặc đặt `JWT_SECRET` bằng chuỗi Base64 mã hóa ít nhất 32 byte ngẫu nhiên để giữ khóa ổn định.

Trong môi trường Cloud có **HTTP Preview riêng tư** đã cấu hình cổng 3000, có thể chạy lệnh sau trên Linux. Thay 3000 bằng cổng được cấp nếu khác. Chỉ dùng `0.0.0.0` khi môi trường đã giới hạn người truy cập và bạn đã đặt mật khẩu riêng.

```sh
APP_BIND_ADDRESS=0.0.0.0 APP_PORT=3000 docker compose up --build -d
```

### Dữ liệu và cách dừng

Compose tạo volume `cnpmproject_mysql_data` theo tên dự án mặc định. Với volume mới, MySQL nạp `backupdata.sql`. Ứng dụng đợi MySQL truy vấn được các bảng cần thiết. Các lần chạy tiếp theo dùng lại dữ liệu.

```sh
docker compose ps
docker compose logs --tail=100 mysql app
docker compose down
```

`docker compose down` giữ dữ liệu. **Chỉ khi muốn xóa toàn bộ dữ liệu Compose của dự án và khởi tạo lại từ đầu**, hãy sao lưu trước rồi chạy `docker compose down -v`, sau đó `docker compose up --build`. Không nạp lại dump vào database đang dùng vì dump có lệnh xóa bảng.

Cấu hình Compose đã chuyển từ `warehouse/docker-compose.yml` sang `compose.yaml` ở gốc repo. Nếu từng chạy Compose cũ ở thư mục `warehouse/`, volume cũ có thể mang tên `warehouse_mysql_data`. Bản này không tự di chuyển hoặc xóa volume đó. Nếu cần dữ liệu cũ, hãy sao lưu và kiểm tra schema trước khi chuyển.

### Xử lý sự cố và chạy thủ công

| Hiện tượng | Cách kiểm tra |
|---|---|
| Không tìm thấy `docker` hoặc không kết nối được daemon | Cài hoặc mở Docker Desktop, hoặc khởi động Docker Engine trên Linux. |
| Không tìm thấy file Compose | Mở thư mục có `compose.yaml`, bỏ tùy chọn `-f warehouse/docker-compose.yml` cũ và kiểm tra `docker compose version`. |
| MySQL báo `unhealthy` | Xem `docker compose logs mysql`, kiểm tra `backupdata.sql` và cấu hình lúc tạo volume. |

Chạy thủ công cần JDK 17, Maven 3.8+ và MySQL 8. Tạo database trống `warehouse_db` với bộ ký tự `utf8mb4`, nạp `backupdata.sql`, rồi trong `warehouse/` đặt `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD` và chạy `mvn spring-boot:run`. Profile `dev` tắt Flyway và không tự sửa schema.

**Quy ước Git:** nhánh `main` ổn định, phát triển trên nhánh `feature/<tên-chức-năng>`, tạo Pull Request để review trước khi merge.

---

📚 Đồ án môn Công nghệ phần mềm — Đại học Bách khoa Hà Nội (HUST)


## Tài liệu triển khai và bàn giao

Xem [hồ sơ triển khai](docs/deploy/README.md) để tra hướng dẫn chạy trên máy sạch, quy trình sao lưu/khôi phục thử và biên bản xác minh. Các bước dựng môi trường hoặc thử phục hồi chỉ thực hiện trên môi trường riêng đã được phê duyệt; không áp dụng trực tiếp lên database đang sử dụng.

## Tài liệu thiết kế kiểm kê và đối soát

Xem [hồ sơ của Nguyễn Xuân Thành](docs/database/README.md) để tra ERD, đề xuất dữ liệu và API kiểm kê, ảnh giao diện và biên bản thử nghiệm. Hai bảng kiểm kê và giao diện trong ảnh thuộc bản thiết kế hoặc bản phát triển cục bộ, đang chờ tích hợp backend và mã nguồn.
