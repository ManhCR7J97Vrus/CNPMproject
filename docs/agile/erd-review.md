# ERD REVIEW – ĐỐI CHIẾU THIẾT KẾ CƠ SỞ DỮ LIỆU

Phiên bản: `bbb37510be26d657006dc78237d41dad9b014672`.

Đối chiếu [backupdata.sql](../../backupdata.sql), [README database](../database/README.md) và [khóa ngoại](../database/foreign-keys.md). Không chạy migration hoặc database.

## Schema hiện có

| Bảng | PK | Chức năng |
|---|---|---|
| users | user_id | Tài khoản, role |
| products | product_id | SKU, danh mục, bảo quản |
| suppliers | supplier_id | Nhà cung cấp |
| supplier_products | product_id, supplier_id | N:N SKU–NCC |
| locations | location_id | Kho, khu vực, ô |
| batches | batch_id | Lô hàng |
| inventory | inventory_id | Tồn theo lô và ô |
| inventory_movements | movement_id | Sổ biến động |
| inbound_orders | inbound_order_id | Phiếu nhập |
| inbound_items | inbound_item_id | Chi tiết nhập |
| outbound_orders | outbound_order_id | Đơn xuất |
| outbound_items | outbound_item_id | Chi tiết xuất |
| shipments | shipment_id | Chuyến vận chuyển |

13 bảng InnoDB, 27 FK, một view v_inventory_available. Danh mục lưu trong products, kho/khu vực trong locations, vai trò enum trong users; không mô tả các bảng roles/categories/warehouses độc lập như bảng hiện có.

## Quan hệ và ràng buộc

products và suppliers N:N qua supplier_products; products 1:N batches; batches và locations đều 1:N inventory; inbound/outbound_orders 1:N items; outbound_orders 1:N shipments theo DDL (không có unique trên FK order); batches, locations và users liên kết inventory_movements. Xem [ERD nhóm](../database/erd.svg) và danh sách FK chi tiết.

Mã SKU/lô/vị trí duy nhất; cặp batch_id/location_id duy nhất; qty_on_hand và qty_reserved không âm, giữ không vượt tồn; qty_picked không vượt giữ; expiry không trước mfg_date khi có giá trị; đơn hủy yêu cầu lý do theo check SQL. Các điều kiện phức tạp cần kiểm thử ở tầng ứng dụng.

## Thiết kế kiểm kê chưa tích hợp

stocktakes và stocktake_lines là hai bảng đề xuất. Phiếu theo một vị trí, ghi người lập/đếm/duyệt và trạng thái; dòng ghi lô, tồn chốt, lượng giữ, số đếm và lý do. Thiết kế mở rộng 15 bảng/33 FK, không phải schema đang hoạt động.

| Mã | Vấn đề | US |
|---|---|---|
| ERD01 | Thiếu stocktakes | US19 |
| ERD02 | Thiếu stocktake_lines và luồng duyệt | US19–20 |
| ERD03 | View khả dụng chưa bao phủ điều kiện ô/lô và bảo quản của ứng dụng | US11–13 |
| ERD04 | reference_no liên kết logic, không FK vật lý tới chứng từ | US24 |
| ERD05 | Thử nghiệm 15 bảng thuộc 8662d2c kèm thay đổi cục bộ, không chứng minh bản chung | US19–25 |

Nguồn: [ERD](../database/erd.svg), [thiết kế kiểm kê](../database/stocktake-api.md), [biên bản cục bộ](../database/verification.md). Đối chiếu DDL và tài liệu; không khẳng định đã kiểm thử mọi hình hoặc schema chạy thật. Chờ Thành, Mạnh xác nhận.
