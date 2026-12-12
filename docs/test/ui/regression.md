# Checklist hồi quy giao diện

Chạy trên bản cuối, sau khi đã có SHA demo. Không thay bằng `mvn test`: các ca dưới đây nhìn menu, thông báo và số tồn trên màn hình. Ca API chỉ dùng khi nút đã bị ẩn.

Đánh dấu Đạt / Lỗi / Chưa chạy. Lỗi chuyển sang [`bug-handoff.md`](bug-handoff.md).

| Ưu tiên | Mã | Việc cần thấy lại | Lần chạy | Kết quả |
|---|---|---|---|---|
| Bắt buộc | UI-01 | Đăng nhập quản lý kho | | Chưa chạy |
| Bắt buộc | UI-02 | Sai mật khẩu, một thông báo chung | | Chưa chạy |
| Bắt buộc | UI-03 | Đăng xuất xóa phiên trên trình duyệt | | Chưa chạy |
| Bắt buộc | UI-04 | Tài khoản vừa khóa không vào được | | Chưa chạy |
| Bắt buộc | UI-06 | Nhân viên không tạo được tài khoản qua API | | Chưa chạy |
| Bắt buộc | UI-08 | SKU trùng bị từ chối | | Chưa chạy |
| Bắt buộc | UI-09 | Ô khóa không nhận hàng | | Chưa chạy |
| Bắt buộc | UI-10 | Số lượng âm không ghi tồn | | Chưa chạy |
| Bắt buộc | UI-11 | Xác nhận nhập lần hai không cộng tồn | | Chưa chạy |
| Bắt buộc | UI-13 | Khách không duyệt đơn và không xem đơn người khác | | Chưa chạy |
| Bắt buộc | UI-14 | Tài xế không mở chuyến của tài xế khác | | Chưa chạy |
| Bắt buộc | UI-15 | Nhân viên không xuất báo cáo | | Chưa chạy |
| Khi có kiểm kê | UI-16 | Đếm và duyệt điều chỉnh theo ca mẫu của Mạnh: 10 → đếm 8 → còn 8, duyệt lại vẫn 8 | | Chưa chạy |

SHA bản chạy: _(điền khi Hồng Anh chốt)_. Người chạy: Nguyễn Hải Đăng. Ngày: _(điền khi chạy)_.
