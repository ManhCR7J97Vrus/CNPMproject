# Phiếu chuyển lỗi cho Nguyễn Việt Anh

Chưa chạy bộ UI trên bản phục vụ nên **chưa có lỗi thực thi** để ghi bước tái hiện. Mẫu dưới đây dùng khi một ca trong [`cases.md`](cases.md) lệch mong đợi. Che mật khẩu, token và dữ liệu khách trước khi đính ảnh vào `evidence/`.

## Mẫu

| Trường | Nội dung |
|---|---|
| Mã | BUG-UI-___ |
| Ca | UI-___ |
| Mức | Chặn demo / Sai số / Giao diện |
| Phiên bản | SHA, ngày, `docker compose` hay chạy Maven |
| Vai trò | |
| Bước lặp lại | |
| Mong đợi | |
| Thực tế | |
| Ảnh | Đường dẫn file đã che |
| Người nhận | Nguyễn Việt Anh |
| Kết quả kiểm tra lại | |

## Việc chưa phải là lỗi đã đo

Kiểm kê (UI-16) chưa có màn hình và API vì dump không có bảng phiếu kiểm kê và mã kiểm kê đã được gỡ. Không lập bug cho đến khi Thành bàn giao UI. Khi có màn hình, chạy lại UI-16 và ca hồi quy cùng mã.

## Dòng gửi Phương

`US02 | 5, 8 | Ma trận quyền và ca UI-01–UI-06, UI-13, UI-14 | docs/ui/role-matrix.md | UI-01, UI-06 | Chưa chạy trên bản phục vụ | docs/ui | | Chu Văn Hào | Chạy UI-01 và UI-06`

`US04 | 5 | Wireframe 9 màn, kiểm kê đánh dấu đang thiết kế | docs/ui/wireframes.html | | Tài liệu | docs/ui/wireframes.html | | Chu Văn Hào | Bổ sung kiểm kê khi có UI`

`US05 | 8, 9 | 16 ca UI và checklist hồi quy | docs/test/ui/cases.md | UI-07–UI-16 | Chưa chạy | docs/test/ui | | Nguyễn Việt Anh | Điền thực tế, ảnh, và bug nếu lệch`
