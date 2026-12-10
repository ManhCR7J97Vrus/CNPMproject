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
- [Quy trình phát triển](#-quy-trình-phát-triển)
- [Thành viên nhóm](#-thành-viên-nhóm)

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

> 📝 *Điều chỉnh bảng trên cho khớp với các chức năng đã hoàn thành trong repo.*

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

CNPM_Proj/
├── src/
│   ├── main/
│   │   ├── java/.../
│   │   │   ├── controller/
│   │   │   ├── service/
│   │   │   ├── repository/
│   │   │   ├── entity/
│   │   │   └── dto/
│   │   └── resources/
│   │       ├── application.properties
│   │       └── static/            # HTML, CSS, JS
│   └── test/
├── docs/                          # tài liệu, ERD, use case
├── pom.xml
└── README.md
```

## 🚀 Cài đặt & chạy dự án

### Yêu cầu

- JDK 17+ *(theo phiên bản dự án dùng)*
- Maven 3.8+
- MySQL 8+
- Git

### Các bước

**1. Clone repository**

```bash
git clone https://github.com/dang170806/CNPM_Proj.git
cd CNPM_Proj
```

**2. Tạo cơ sở dữ liệu**

Nạp `backupdata.sql` trong MySQL Workbench, chọn database `warehouse_db`, rồi chạy `warehouse/sql/upgrade-business-rules.sql` trước khi khởi động ứng dụng.


**3. Cấu hình kết nối** trong `src/main/resources/application.yml`:

```datasource:
url=jdbc:mysql://localhost:3306/warehouse_db
username=root
password=your_password
ddl-auto=validate
```

**4. Chạy ứng dụng**

```bash
mvn spring-boot:run
```

**5. Truy cập:** <http://localhost:8090>



**Quy ước Git:** nhánh `main` ổn định, phát triển trên nhánh `feature/<tên-chức-năng>`, tạo Pull Request để review trước khi merge.

---

📚 Đồ án môn Công nghệ phần mềm — Đại học Bách khoa Hà Nội (HUST)
