# US02 — Ma trận vai trò × thao tác

Người phụ trách: Nguyễn Hải Đăng. Đối chiếu mã tại `SecurityConfig` (mọi `/api/v1/**` trừ health và login phải có JWT) và `@PreAuthorize` trên từng controller. Menu ẩn theo `static/js/navigation.js`; ẩn menu không thay quyền API.

Ký hiệu: **Được** = API cho phép. **Ẩn** = menu không hiện và API từ chối. **Xem** = đọc, không ghi.

| Thao tác | ADMIN | MANAGER | STAFF | CUSTOMER | DRIVER |
|---|---|---|---|---|---|
| Đăng nhập / đăng xuất | Được | Được | Được | Được | Được |
| Tài khoản đã khóa (`is_active = 0`) | Không đăng nhập được. Thông báo giống sai mật khẩu | | | | |
| Xem và sửa hồ sơ của chính mình | Được | Được | Được | Được | Được |
| Tạo, sửa, vô hiệu hóa tài khoản | Được | Ẩn. `GET/POST /api/v1/users` → 403 | Ẩn → 403 | Ẩn → 403 | Ẩn → 403 |
| Xem danh mục SKU, nhà cung cấp, vị trí, tồn | Ẩn menu kho | Được | Xem. Không tạo/sửa | Ẩn, trừ catalog khi đặt hàng | Ẩn |
| Tạo hoặc sửa SKU, nhà cung cấp, vị trí | Ẩn | Được | Ẩn nút. API ghi → 403 | 403 | 403 |
| Tạo phiếu nhập, nhận hàng | Ẩn | Được | Được | 403 | 403 |
| Xác nhận nhập kho | Ẩn | Được | Nút xác nhận chỉ hiện với MANAGER. `POST .../confirm` → 403 | 403 | 403 |
| Tạo đơn xuất | Ẩn | 403. Chỉ CUSTOMER được `POST /outbound-orders` | 403 | Được. Chỉ đơn của mình | 403 |
| Xem đơn xuất | Ẩn | Mọi đơn | Mọi đơn | Chỉ đơn `customer_user_id` của mình. Đơn người khác → 404 | 403 |
| Duyệt, hủy, phân bổ lại đơn | Ẩn | Được | 403 | 403 | 403 |
| Lấy hàng, đóng gói, bàn giao | Ẩn | Được | Được | 403 | 403 |
| Tạo chuyến, xem danh sách tài xế | Ẩn | Được | Xem chuyến, không tạo | 403 | 403 |
| Xem chuyến | Ẩn | Mọi chuyến `GET /shipments` | Mọi chuyến | 403 | Chỉ `GET /shipments/mine` và chuyến gán `driver_user_id` của mình. Chuyến khác → 404 |
| Báo cáo, dashboard quản lý, truy vết lô | Ẩn | Được | Cảnh báo tồn được xem. Báo cáo và truy vết → 403 | 403 | 403 |
| Kiểm kê, duyệt điều chỉnh | Chưa có API | Chưa có API | Chưa có API | Chưa có API | Chưa có API |

## Quy tắc cần nhớ khi kiểm tra

1. Đăng xuất chỉ xóa `sessionStorage` khóa `warehouse.session` rồi về trang đăng nhập. Server không lưu phiên.
2. Trang HTML tĩnh được mở không cần token, nhưng script `requireRole` đá về đăng nhập hoặc tổng quan. Thử quyền phải gọi API kèm `Authorization: Bearer`.
3. Khách và tài xế bị từ chối dữ liệu của người khác bằng **404**, không phải 403, để không lộ sự tồn tại của đơn hoặc chuyến.
4. Ô khóa (`locations.is_locked = 1`, mẫu `A-02-02`) không được dùng làm nơi nhận hoặc chuyển tới.
5. Số lượng đặt, nhận và lấy dùng `@Positive`. Số âm hoặc 0 bị Bean Validation từ chối trước khi ghi tồn.
