# USE CASE – HỆ THỐNG QUẢN LÝ KHO HÀNG

Phiên bản đối chiếu: `bbb37510be26d657006dc78237d41dad9b014672`. Các quyền được đối chiếu từ Controller và [ma trận vai trò](../ui/role-matrix.md); chưa phải kết quả kiểm thử toàn bộ quyền.

## Actor

ADMIN quản trị tài khoản; MANAGER quản lý kho, danh mục, phê duyệt và báo cáo; STAFF thực hiện nghiệp vụ kho; CUSTOMER tạo và xem đơn của mình; DRIVER xem chuyến được giao. ADMIN không mặc định kế thừa quyền nghiệp vụ MANAGER.

## Use Case hiện có

| Mã | Chức năng | Actor | US |
|---|---|---|---|
| UC01 | Đăng nhập, đăng xuất, hồ sơ | Tất cả | US02 |
| UC02 | Quản lý tài khoản | ADMIN | US02 |
| UC03 | Xem catalog | CUSTOMER, STAFF, MANAGER | US04, US10 |
| UC04 | Tra cứu SKU, nhà cung cấp | STAFF, MANAGER | US04 |
| UC05 | Tạo/sửa SKU và nhà cung cấp | MANAGER | US04 |
| UC06 | Tra cứu/gợi ý vị trí | STAFF, MANAGER | US05 |
| UC07 | Tạo/sửa vị trí | MANAGER | US05 |
| UC08 | Tra cứu tồn và lô | STAFF, MANAGER | US06 |
| UC09 | Lập, xem, sửa phiếu nhập | STAFF, MANAGER | US07 |
| UC10 | Ghi thực nhận | STAFF, MANAGER | US07 |
| UC11 | Xác nhận nhập | MANAGER | US08 |
| UC12 | Tạo đơn | CUSTOMER | US10 |
| UC13 | Xem đơn của mình | CUSTOMER | US10 |
| UC14 | Tra cứu các đơn | STAFF, MANAGER | US10–11 |
| UC15 | Gợi ý phân bổ lô | STAFF, MANAGER | US12–13 |
| UC16 | Duyệt/phân bổ lại | MANAGER | US11–13 |
| UC17 | Lấy hàng/đóng gói | STAFF, MANAGER | US15 |
| UC18 | Phân công tài xế/tạo chuyến | MANAGER | US16 |
| UC19 | Xem các chuyến | STAFF, MANAGER | US16 |
| UC20 | Xem chuyến được giao | DRIVER | US16–17 |
| UC21 | Bàn giao | STAFF, MANAGER | US17 |
| UC22 | Hủy đơn | MANAGER | US18 |
| UC28 | Điều chuyển | STAFF, MANAGER | US21 |
| UC29 | Cảnh báo tồn | STAFF, MANAGER | US22 |
| UC30 | Dashboard/báo cáo | MANAGER | US23 |
| UC31 | Truy vết lô/biến động | MANAGER | US24 |

ADMIN có quyền đọc tùy chọn nhà cung cấp qua /api/v1/suppliers/options, không có quyền ghi nhà cung cấp. DRIVER chỉ có quyền tra cứu chuyến được giao theo API đã đối chiếu.

## Use Case dự kiến, chưa tích hợp tại mốc này

| Mã | Chức năng | Actor dự kiến | US |
|---|---|---|---|
| UC23 | Xem phiếu kiểm kê | STAFF, MANAGER | US19 |
| UC24 | Lập phiếu kiểm kê | MANAGER | US19 |
| UC25 | Ghi số đếm | STAFF, MANAGER | US19 |
| UC26 | Duyệt điều chỉnh | MANAGER | US20 |
| UC27 | Hủy phiếu kiểm kê | MANAGER | US19–20 |

Nguồn thiết kế: [Stocktake API](../database/stocktake-api.md). Các chức năng trên chưa có Controller/schema tích hợp tại bbb37510.

## Đặc tả luồng chính

- UC11: phiếu đã ghi thực nhận; MANAGER xác nhận qua POST /api/v1/inbound-orders/{id}/confirm; cập nhật tồn, ghi IN. Kiểm tra sai quyền, ô khóa, sai bảo quản và xác nhận lặp.
- UC16: MANAGER duyệt đơn qua POST /api/v1/outbound-orders/{id}/approve; phân bổ, giữ chỗ; từ chối thiếu tồn, trạng thái sai và duyệt lặp. Kiểm thử đồng thời trên MySQL.
- UC21: STAFF/MANAGER bàn giao qua POST /api/v1/outbound-orders/{id}/handover; giảm tồn, giải phóng giữ, ghi OUT; kiểm tra sai trạng thái, thiếu chuyến, lặp.
- UC24–27 (thiết kế): MANAGER lập phiếu COUNTING; STAFF/MANAGER đếm đủ dòng, nộp SUBMITTED; MANAGER duyệt APPROVED hoặc hủy CANCELLED. Kiểm tra giữ chỗ, ghi ADJUST, giao dịch và xử lý hàng hỏng; chưa nghiệm thu.

US14 và các ngoại lệ giao nhận US18 chưa đủ bằng chứng. Không thêm include/extend khi chưa xác định quan hệ nghiệp vụ.

## Sơ đồ

![UC-00 tổng quan](diagrams/uc-00-overview.svg)

| Sơ đồ | Liên kết |
|---|---|
| UC-01 Quản trị | [SVG](diagrams/uc-01-administration.svg) |
| UC-02 Nhập | [SVG](diagrams/uc-02-inbound.svg) |
| UC-03 Xuất | [SVG](diagrams/uc-03-outbound.svg) |
| UC-04 Giao nhận | [SVG](diagrams/uc-04-shipment.svg) |
| UC-05 Tồn, kiểm kê, báo cáo | [SVG](diagrams/uc-05-inventory.svg) |

Nét đứt/màu vàng biểu thị thiết kế chưa triển khai. Sơ đồ này phục vụ mốc cũ, không thay thế sơ đồ do nhóm bổ sung sau.
