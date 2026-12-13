# US05 — 16 ca kiểm thử giao diện

Người phụ trách: Nguyễn Hải Đăng. Người làm lại theo tài liệu này: Chu Văn Hào.

Mỗi ca có một nhánh đúng và các ca lỗi nằm cùng nhóm nghiệp vụ. Cột **Thực tế** và **Trạng thái** để trống cho đến khi chạy trên bản đang phục vụ. Không điền "đạt" khi mới đọc mã. Ảnh chụp để trong `docs/test/ui/evidence/`, che mật khẩu và token.

Tài khoản mẫu khi Compose bật `WAREHOUSE_DEMO=true` (mật khẩu mặc định trong README, không ghi lại ở đây): `demo_admin`, `manager`, `staff`, `customer`, `customer2`, `driver`. Tài khoản `tx_cuong` trong dump đang tắt.

Cách gọi API khi nút đã bị ẩn: đăng nhập trên giao diện, lấy `accessToken` trong `sessionStorage` khóa `warehouse.session`, rồi gửi `Authorization: Bearer <token>`.

| Mã | US | Vai trò | Dữ liệu | Bước | Mong đợi | Thực tế | Trạng thái |
|---|---|---|---|---|---|---|---|
| UI-01 | US02 | MANAGER | Tài khoản `manager` đang hoạt động | 1. Mở `/`. 2. Nhập đúng tên và mật khẩu. 3. Gửi form | Vào tổng quan. Thấy tên và nút Đăng xuất. Menu có Nhập, Xuất, không có Tài khoản | | Chưa chạy |
| UI-02 | US02 | — | Tên `manager`, mật khẩu sai | 1. Mở `/`. 2. Gửi mật khẩu sai | Ở lại trang đăng nhập. Một thông báo: tên đăng nhập hoặc mật khẩu không hợp lệ. Không có token | | Chưa chạy |
| UI-03 | US02 | STAFF | Đã đăng nhập `staff` | 1. Bấm Đăng xuất. 2. Bấm Quay lại của trình duyệt. 3. Mở `/pages/products.html` | Về `/`. `sessionStorage` không còn `warehouse.session`. Trang nghiệp vụ đá về đăng nhập | | Chưa chạy |
| UI-04 | US02 | ADMIN, rồi STAFF | `staff` đang hoạt động | 1. `demo_admin` mở Tài khoản, tắt hoạt động của `staff`. 2. Đăng xuất. 3. Đăng nhập `staff` bằng mật khẩu cũ. 4. Admin bật lại `staff` | Bước 3 cùng thông báo với UI-02. Sau bước 4, `staff` đăng nhập được | | Chưa chạy |
| UI-05 | US02 | ADMIN | Tên đăng nhập mới, chưa tồn tại | 1. `demo_admin` mở Tài khoản. 2. Để trống họ tên và gửi. 3. Điền đủ họ tên, mật khẩu ≥ 8 ký tự, vai trò STAFF, rồi lưu | Bước 2 báo lỗi tại họ tên, không tạo dòng. Bước 3 thấy tài khoản mới, trạng thái Hoạt động | | Chưa chạy |
| UI-06 | US02 | STAFF | Token của `staff` | 1. Đăng nhập `staff`. 2. Gõ tay `/pages/users.html`. 3. `POST /api/v1/users` với token đó, body hợp lệ | Bước 2 về tổng quan, không thấy form. Bước 3 HTTP 403, không tạo user | | Chưa chạy |
| UI-07 | US05 | MANAGER | SKU mới, mã chưa có, điều kiện AMBIENT | 1. `manager` mở Hàng hóa. 2. Điền mã, tên, đơn vị, AMBIENT, tồn tối thiểu 0. 3. Lưu | Bảng có dòng mới. Mã được chuẩn hóa chữ hoa | | Chưa chạy |
| UI-08 | US05 | MANAGER | SKU `MI-HH-001` đã có trong dump | 1. `manager` bấm Thêm SKU. 2. Nhập đúng mã `MI-HH-001` và các trường bắt buộc. 3. Lưu | Không thêm dòng. Báo mã SKU đã được sử dụng | | Chưa chạy |
| UI-09 | US05 | MANAGER | Ô mới, mã chưa dùng | 1. Mở Vị trí kho. 2. Tạo ô AMBIENT, không khóa. 3. Sửa ô đó, bật khóa, lưu | Ô xuất hiện trong danh sách. Sau khi khóa, phiếu nhập không chọn được ô này để nhận hàng | | Chưa chạy |
| UI-10 | US05 | STAFF | Phiếu nhập nháp, một dòng SKU | 1. `staff` tạo phiếu với số lượng đặt `0` hoặc `-1`. 2. Tạo phiếu số lượng `1`, nhận hàng với số nhận `-1` | Cả hai lần đều không ghi tồn. Form hoặc API báo số lượng không hợp lệ | | Chưa chạy |
| UI-11 | US05 | STAFF rồi MANAGER | Nhà cung cấp đang hoạt động, ô không khóa, SKU có tồn đầu đã ghi lại | 1. `staff` tạo phiếu 10 đơn vị và nhận đủ, tình trạng GOOD. 2. `manager` xác nhận. 3. `manager` bấm xác nhận lần nữa | Sau bước 2 tồn thực tăng đúng 10. Sau bước 3 tồn không tăng thêm và không có bút toán IN thứ hai | | Chưa chạy |
| UI-12 | US05 | CUSTOMER | `customer`, SKU đang bán, địa chỉ giao | 1. Đăng nhập `customer`. 2. Tạo đơn 1 đơn vị, ưu tiên STANDARD, địa chỉ không trống | Đơn trạng thái NEW. Menu không có Duyệt. Danh sách chỉ có đơn của `customer` | | Chưa chạy |
| UI-13 | US02 | CUSTOMER | Token `customer`, một đơn của `customer2` | 1. `customer` mở danh sách đơn, đối chiếu không thấy mã đơn của `customer2`. 2. `GET /api/v1/outbound-orders/{id-của-customer2}`. 3. `POST .../approve` với cùng token | Bước 2 HTTP 404. Bước 3 HTTP 403. Tồn và số giữ không đổi | | Chưa chạy |
| UI-14 | US05 | MANAGER rồi DRIVER | Đơn PACKED, tài xế `driver` và `tx_son` nếu đã gán trong dump | 1. `manager` phân công đơn đã đóng gói cho `driver`. 2. Đăng nhập `driver`, mở Vận chuyển. 3. `GET /api/v1/shipments/{id-của-tx_son}` bằng token `driver` | Bước 2 chỉ liệt kê chuyến của `driver`. Bước 3 HTTP 404 | | Chưa chạy |
| UI-15 | US05 | MANAGER rồi STAFF | Khoảng ngày có phát sinh trong dump | 1. `manager` mở Báo cáo, chọn từ ngày và đến ngày, xem bảng. 2. Đăng nhập `staff`, gõ `/pages/reports.html`. 3. `GET /api/v1/reports/stock-summary` bằng token `staff` | Bước 1 có bảng hoặc CSV. Bước 2 về tổng quan. Bước 3 HTTP 403 | | Chưa chạy |
| UI-16 | US19 | MANAGER | Chưa có phiếu kiểm kê | 1. Tìm menu Kiểm kê. 2. `GET /api/v1/stocktakes` bằng token `manager` | Không có màn hình. API không tồn tại (404 hoặc 401/403 tùy bộ lọc, không trả phiếu). Giữ ca này đến khi Thành bàn giao UI | | Chưa chạy — bị chặn vì chưa có chức năng |

## Ca Hào chạy lại chỉ với tài liệu này

- Đúng quyền: **UI-01** hoặc **UI-12**.
- Sai quyền: **UI-06** bước 3 hoặc **UI-13** bước 3.

Ảnh và kết quả điền vào bảng trên, rồi gửi Phương một dòng theo mẫu trong file phân công.
