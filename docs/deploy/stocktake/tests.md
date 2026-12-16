# Kế hoạch kiểm thử US19–US20

**Trạng thái chung ngày 13/12/2026** — 26 ca thiết kế, 0 ca đã chạy, 26 ca bị chặn do thiếu bản tích hợp. Kết quả dưới đây là kỳ vọng. Mã ST dùng cho truy vết kịch bản, chưa có phương thức test tự động tương ứng.

Dùng [KT-28, KT-29 và KT-30](../../test/mysql-workflows/test-scenarios.md) của Nguyễn Việt Anh. UT kiểm tra logic riêng, IT kiểm tra qua API và MySQL, E2E kiểm tra cả UI. Mỗi ca bắt đầu với dữ liệu độc lập. Mặc định quản lý mở phiếu tại ô hoạt động có 10 đơn vị, giữ 0. Nhân viên đếm 8 có lý do trước các ca duyệt. Đối chiếu tồn, giữ, trạng thái và số ADJUST theo mã phiếu sau từng thao tác.

## US19 • KT-28

| Mã | Loại | Thao tác | Mong đợi |
|---|---|---|---|
| ST01 | IT | Mở phiếu, đọc danh sách và chi tiết | COUNTING, đúng ô, snapshot 10/0, số đếm NULL |
| ST02 | IT | STAFF tạo, khách đọc, người chưa đăng nhập đọc | Lần lượt 403, 403, 401. Không tạo phiếu |
| ST03 | IT | Tạo tại ô khóa, ô ngừng hoạt động, ô trống | Ô khóa trả 422, cả ba bị từ chối |
| ST04 | IT | Hai quản lý mở đồng thời cùng ô | Chỉ một phiếu mở, yêu cầu còn lại 409 |
| ST05 | UT | Nộp −1, 1.5, 2147483648 | Từ chối từng giá trị, giữ COUNTING |
| ST06 | UT | Bỏ trống rồi thử đếm 0 có lý do | Trống bị chặn, 0 được nhận nếu giữ 0 |
| ST07 | UT | Thiếu dòng, lặp dòng, dòng phiếu khác | Từ chối toàn bộ từng lần gửi |
| ST08 | UT | Lệch nhưng lý do trống, toàn khoảng trắng hoặc 256 ký tự | Từ chối, không lưu một phần |
| ST09 | IT | Giữ 2, đếm 1 rồi thử 2 có lý do | Chặn 1, nhận 2. Tồn vẫn 10 |
| ST10 | IT | Nộp đủ hai dòng theo [mẫu](api.md), nộp lại | SUBMITTED, lưu người và giờ, tồn 15, chặn gửi lại |
| ST11 | IT | Trong cả hai trạng thái mở, thử nhập lô mới, xuất, giữ, trả giữ và chuyển hai chiều | Chặn từng thao tác tại ô, ô khác độc lập vẫn dùng được |
| ST12 | IT | Cho tạo phiếu cạnh tranh với chuyển ô | Hoặc chốt sau chuyển hoặc chặn chuyển. Không mất lô hay chốt nửa giao dịch |

## US20 • KT-29

| Mã | Loại | Thao tác | Mong đợi |
|---|---|---|---|
| ST13 | IT | STAFF gọi duyệt và hủy trực tiếp | 403, phiếu và sổ giữ nguyên |
| ST14 | UT | Duyệt khi COUNTING hoặc CANCELLED | Từ chối, 0 bút toán |
| ST15 | IT | Đếm 10, duyệt | APPROVED, tồn 10, 0 bút toán |
| ST16 | IT | Đếm 8, quản lý duyệt | Trước 10, sau 8, một ADJUST −2, đúng mã, lý do, người và giờ |
| ST17 | IT | Đếm 12 có lý do, duyệt | Tồn 12, một ADJUST +2 |
| ST18 | IT | Gửi lại yêu cầu ST16 | Tồn 8, tổng cộng một ADJUST, giữ người và giờ duyệt cũ |
| ST19 | IT | Hai phiên cùng duyệt phiếu đang chờ | Một lần ghi, tồn 8. Đối chiếu cả hai phản hồi |
| ST20 | IT | Hủy ở mỗi trạng thái mở, thử thiếu lý do trước | Thiếu lý do bị chặn. Hủy hợp lệ lưu người, giờ, lý do, 0 ADJUST, mở lại được nếu ô hợp lệ |
| ST21 | IT | Duyệt và hủy đồng thời | Một kết quả cuối, APPROVED/8/1 hoặc CANCELLED/10/0 |
| ST22 | UT | Giả lập số dư hoặc lượng giữ đã đổi sau chốt | Xung đột, giữ SUBMITTED, 0 bút toán |
| ST23 | IT | Hai dòng đều lệch, giả lập lỗi khi ghi dòng thứ hai trong bộ test | Hoàn tác cả hai dòng và sổ, giữ SUBMITTED |
| ST24 | IT | Kiểm tra cờ khóa thủ công khi kết thúc phiếu | Giải phóng khóa kiểm kê, giữ nguyên khóa thủ công |
| ST25 | E2E | Đăng và Thành thử hai lô 10/2 và 5/0, đếm 8 và 5, duyệt hai lần | 15 → 13, giữ 2, một dòng −2. Đối chiếu UI-16 và báo cáo |

## ST26 • KT-30 và R-15

Dùng một SKU mới, đầu kỳ 0. Mỗi bước lưu mã chứng từ, ảnh đã che thông tin nhạy cảm và số liệu thực đo.

| Bước | Thực | Giữ | Khả dụng |
|---|---:|---:|---:|
| Nhập 10 và gửi lại cùng xác nhận | 10 | 0 | 10 |
| Duyệt xuất 4 | 10 | 4 | 6 |
| Hủy trước bàn giao | 10 | 0 | 10 |
| Đơn mới 4, duyệt, lấy, đóng gói và bàn giao | 6 | 0 | 6 |
| Đếm 5 và duyệt | 5 | 0 | 5 |

Kiểm tra 0 + 10 − 4 − 1 = 5 và truy vết cùng mã lô. Khi bị chặn ở bước nào, ghi số đo cuối cùng và lý do. Chạy lại [R-13, R-14, R-15](../../test/mysql-workflows/regression-checklist.md) khi có bản tích hợp.

## Phiếu ghi kết quả cho từng lần chạy

| SHA, ngày, người chạy | Môi trường và dữ liệu | Mã ST | Thực đo, HTTP, phiếu | Trạng thái, lỗi | Link bằng chứng, người kiểm tra |
|---|---|---|---|---|---|
| Chờ bản tích hợp | Chưa dựng | — | Chưa đo | Chặn | Chưa có |

Phương án chờ phê duyệt là dùng MySQL 8.4 riêng với dữ liệu giả, xác nhận đúng máy chủ và schema thử, chạy UT trước rồi IT và E2E. Ghi số đạt, thất bại, lỗi, bỏ qua theo Surefire. Kiểm tra [BUG-02 và BUG-03](../../test/mysql-workflows/defect-log.md) trước khi kết luận về lỗi kiểm kê.
