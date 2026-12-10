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

Gồm 12 bảng chính:

`users` · `suppliers` · `products` · `locations` · `batches` · `inventory` · `inbound_orders` · `inbound_order_items` · `outbound_orders` · `outbound_order_items` · `shipments` · `inventory_movements`

## 📁 Cấu trúc thư mục

```text
CNPMproject/
├── backupdata.sql                 # Database MySQL mẫu
├── README.md
└── warehouse/
    ├── pom.xml                    # Maven, Java 17
    ├── sql/upgrade-business-rules.sql
    └── src/
        ├── main/java/com/warehouse/
        ├── main/resources/
        │   ├── application.yml
        │   ├── application-dev.yml
        │   └── static/            # HTML, CSS, JavaScript
        └── test/java/com/warehouse/
```

## 🚀 Cài đặt & chạy dự án

### 1. Chuẩn bị môi trường

Cài **JDK 17 trở lên**, **Maven 3.8 trở lên**, **MySQL Server 8 trở lên** và **Git**. Có thể dùng MySQL Workbench để nhập dữ liệu. Kiểm tra trong terminal:

```powershell
java -version
mvn -version
git --version
```

`mvn -version` phải hiển thị Java 17 trở lên. Nếu không tìm thấy lệnh, thêm thư mục `bin` của Java/Maven/Git vào `PATH`, đặt `JAVA_HOME` trỏ tới thư mục JDK rồi mở lại terminal. Repo chưa có Maven Wrapper nên cần cài Maven riêng.

### 2. Clone repo

```powershell
git clone https://github.com/ManhCR7J97Vrus/CNPMproject.git
cd CNPMproject
```

Nếu đã clone trước đó, cập nhật bằng `git switch main` và `git pull --ff-only origin main` khi các thay đổi cục bộ đã được lưu.

### 3. Tạo và nhập database MySQL

Khởi động MySQL Server, kết nối bằng MySQL Workbench rồi chạy:

```sql
CREATE DATABASE IF NOT EXISTS warehouse_db
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE warehouse_db;
```

Trong Workbench, chọn `warehouse_db` làm schema mặc định, mở và chạy lần lượt:

1. `backupdata.sql` ở thư mục gốc repo.
2. `warehouse/sql/upgrade-business-rules.sql` trên cùng schema `warehouse_db`.

Chỉ nhập dump vào database dùng để chạy thử: `backupdata.sql` có lệnh xóa và tạo lại các bảng mẫu. Script nâng cấp bổ sung quan hệ nhà cung cấp–SKU và tài khoản tài xế, cần chạy trước khi mở ứng dụng.

### 4. Cấu hình và chạy ứng dụng

Mở **PowerShell** tại thư mục gốc `CNPMproject`, chạy đoạn sau và thay mật khẩu MySQL bằng mật khẩu trên máy bạn:

```powershell
cd warehouse
$env:DB_HOST = 'localhost'
$env:DB_PORT = '3306'
$env:DB_NAME = 'warehouse_db'
$env:DB_USER = 'root'
$env:DB_PASSWORD = '<mat-khau-MySQL-tren-may-ban>'

# Tạo khóa JWT Base64 ngẫu nhiên cho phiên chạy cục bộ.
$jwtBytes = New-Object byte[] 32
$rng = [Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($jwtBytes)
$rng.Dispose()
$env:JWT_SECRET = [Convert]::ToBase64String($jwtBytes)

mvn spring-boot:run
```

Nếu MySQL dùng cổng hoặc tài khoản khác, sửa `DB_PORT` và `DB_USER` tương ứng. Nếu đã đặt `DB_URL` từ một dự án khác, xóa bằng `Remove-Item Env:DB_URL -ErrorAction SilentlyContinue` trước khi chạy vì biến này ưu tiên hơn `DB_HOST`/`DB_PORT`/`DB_NAME`.

Maven tải thư viện trong lần chạy đầu nên cần Internet. Đợi log hiển thị `Started WarehouseApplication`, sau đó mở **[http://localhost:8090](http://localhost:8090)**. Giữ terminal mở; nhấn `Ctrl+C` để dừng. Giao diện được Spring Boot phục vụ cùng backend, không cần chạy npm hoặc mở HTML bằng Live Server.

Lệnh trên dùng profile `dev` đã đặt trong `pom.xml`. Profile này tắt Flyway và đặt Hibernate `ddl-auto: none`, nên phải nhập database và script nâng cấp thủ công. Các lệnh `$env:...` chỉ áp dụng trong terminal hiện tại; mở terminal mới thì thiết lập lại.

### 5. Đăng nhập

Database mẫu có các tài khoản như `admin`, `ql_hoa`, `nv_tuan`, `kh_minhanh`, `tx_son` với vai trò khác nhau. Dùng mật khẩu mẫu do nhóm cung cấp; file SQL chỉ lưu mật khẩu đã băm BCrypt nên không thể đọc ra mật khẩu gốc từ đó.

`WAREHOUSE_ADMIN_PASSWORD` chỉ tạo tài khoản `admin` nếu chưa tồn tại, không đổi mật khẩu của `admin` đã có trong dump. Sau khi đăng nhập quản trị, có thể tạo tài khoản mới tại màn hình Tài khoản.

### 6. Kiểm thử và chạy file JAR

Trong thư mục `warehouse`, chạy kiểm thử:

```powershell
mvn test
```

Để đóng gói và chạy JAR, giữ các biến môi trường ở bước 4 trong cùng terminal:

```powershell
mvn package
java -jar target/warehouse-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev
```

Cần chỉ định `dev` khi chạy JAR; profile mặc định của lệnh Maven `spring-boot:run` không tự áp dụng cho `java -jar`.

### Lỗi thường gặp và lưu ý

| Hiện tượng | Cách xử lý |
|---|---|
| `mvn` hoặc `java` không được nhận diện | Kiểm tra `PATH`, `JAVA_HOME` và mở lại terminal. |
| `Connection refused` / `Communications link failure` | Bật MySQL Server, kiểm tra host và cổng ở bước 4. |
| `Access denied for user` | Kiểm tra tài khoản, mật khẩu và quyền truy cập database MySQL. |
| Thiếu bảng `supplier_products` hoặc cột `driver_user_id` | Chạy `warehouse/sql/upgrade-business-rules.sql` trên database đã nhập. |
| Cổng `8090` đang được dùng | Dừng ứng dụng cũ hoặc đặt `$env:SERVER_PORT = '8091'` trước khi chạy, rồi mở cổng mới. |
| `401` / không đăng nhập được | Kiểm tra tài khoản đang hoạt động và mật khẩu mẫu; đăng nhập lại nếu vừa đổi khóa JWT. |
| Một số API trả `501` | Database mẫu chưa hỗ trợ đầy đủ kiểm kê, cách ly và một số chức năng mở rộng; xem [giới hạn database](warehouse/README.md#giới-hạn-do-cấu-trúc-dump). |

Sau khi clone, chạy theo các bước Maven ở trên. Thư mục build `target/` và dữ liệu cục bộ `.warehouse-local/` không được cung cấp qua Git.

**Quy ước Git:** nhánh `main` ổn định, phát triển trên nhánh `feature/<tên-chức-năng>`, tạo Pull Request để review trước khi merge.

---

📚 Đồ án môn Công nghệ phần mềm — Đại học Bách khoa Hà Nội (HUST)
