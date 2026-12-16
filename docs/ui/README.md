# US04 — Wireframe giao diện kho

Người phụ trách: Nguyễn Hải Đăng. Tiêu chí checklist: **5. Prototype / Wireframe**.

Wireframe nằm ở [`wireframes.html`](wireframes.html). Mở file bằng trình duyệt. Bấm tên màn ở cột trái để chuyển. Chữ trong khung có thể sửa trực tiếp trên trang (`contenteditable`); lưu lại bằng cách sửa cùng đoạn trong file HTML.

## Trạng thái màn hình

| Màn | File giao diện đang chạy | Trạng thái wireframe |
|---|---|---|
| Đăng nhập | `warehouse/src/main/resources/static/index.html` | Khớp bản đang chạy |
| Tài khoản | `static/pages/users.html` | Khớp bản đang chạy. Chỉ ADMIN thấy menu |
| Danh mục SKU | `static/pages/products.html` | Khớp bản đang chạy. STAFF chỉ xem |
| Vị trí kho | `static/pages/locations.html` | Khớp bản đang chạy. STAFF chỉ xem |
| Nhập kho | `static/pages/inbound-*.html` | Khớp bản đang chạy. Xác nhận nhập chỉ MANAGER |
| Xuất kho | `static/pages/outbound-*.html` | Khớp bản đang chạy. Khách tạo đơn; quản lý duyệt |
| Giao nhận | `static/pages/my-shipments.html` | Khớp bản đang chạy. Tài xế chỉ thấy chuyến của mình |
| Báo cáo | `static/pages/reports.html` | Khớp bản đang chạy. Chỉ MANAGER |
| Kiểm kê | Không còn trang | **Đang thiết kế.** Chờ SQL và API của Thành và Mạnh (US19, US20) |

Dấu `*` trên wireframe là trường bắt buộc theo DTO và form hiện tại. Khối viền đứt là thông báo lỗi. Nút gạch chéo là thao tác vai trò đó không được làm; giao diện ẩn nút, API vẫn phải trả 403 hoặc 404 nếu gọi thẳng.

Ma trận quyền: [`role-matrix.md`](role-matrix.md).
