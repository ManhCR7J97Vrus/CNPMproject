# Checklist hồi quy

Chạy trên SHA cuối sau khi mọi sửa lỗi đã merge. Mỗi dòng ghi kết quả thật, ngày, người chạy. Để trống cho đến khi chạy. Sau mỗi lần sửa lỗi, chạy lại các dòng có tác động tới vùng sửa.

## 1. Tự động

| # | Việc | Lệnh / nơi chạy | Mong đợi | Kết quả |
|---|---|---|---|---|
| R-01 | Biên dịch và unit test | `mvn clean test` trong `warehouse/` | 127 test chạy, 0 lỗi; ca tích hợp bị bỏ qua nếu không đặt `WAREHOUSE_MYSQL_TEST` | Lượt 13/12, `79b6300`: 139 chạy, 0 lỗi, 12 bỏ qua (tích hợp) |
| R-02 | Tích hợp MySQL | `mvn clean verify` với `WAREHOUSE_MYSQL_TEST=true` và `SPRING_PROFILES_ACTIVE=dev` trên schema thử vừa dựng lại | 12 test chạy, 0 bỏ qua. Ghi cả Surefire | Lượt 13/12: không profile → lỗi Flyway (BUG-02); profile `dev` → `login("admin")` 401 (BUG-03). Chưa chạy được |
| R-03 | Không có test bị bỏ qua ngầm | Đọc `target/surefire-reports/*.txt` | Tổng `Skipped` = 0 hoặc có giải thích | |

## 2. Thủ công / kịch bản (API hoặc giao diện)

| # | Ca | Thao tác tóm tắt | Mong đợi | Liên kết | Kết quả |
|---|---|---|---|---|---|
| R-04 | Nhập lặp | Xác nhận cùng phiếu hai lần | Tồn tăng đúng một lần, một bút toán IN | KT-09, KT-11, UI-11 | |
| R-05 | Duyệt lặp | `approve` cùng đơn hai lần | Giữ đúng một lần | KT-19 | |
| R-06 | Đơn cạnh tranh | Hai đơn 8 trên tồn 10, duyệt song song | Một thành công, một 409; giữ = 8 | KT-20 | |
| R-07 | Hủy trả phần giữ | Duyệt rồi hủy trước lấy hàng | Giữ về 0, tồn thực không đổi | KT-21 | |
| R-08 | Bàn giao | Lấy, đóng gói, gán tài xế, bàn giao | Tồn thực giảm đúng một lần; chứng từ OUT duy nhất | KT-26 | |
| R-09 | Bàn giao lặp | Gọi bàn giao lần hai | Không ghi thêm. Ghi hành vi thực tế | GAP-01 | |
| R-10 | Chuyển ô | Chuyển 4 từ ô A sang B | Nguồn −4, đích +4, tổng lô không đổi | KT-13, KT-16 | |
| R-11 | Ô khóa | Nhập vào ô vừa khóa | Từ chối, không ghi dở | KT-10 | |
| R-12 | FEFO/FIFO | Xem đề xuất lô | Đúng thứ tự, không giữ chỗ khi chỉ xem | KT-18 | |
| R-13 | Báo cáo | Báo cáo một ngày trên bộ DS-07 | Đầu 20, nhập 2, ròng 0, cuối 22 | KT-16 | |
| R-14 | Kiểm kê duyệt −2 | 10 đếm 8, duyệt, duyệt lại | 8, một bút toán −2 | KT-28, KT-29 | **Chặn** đến khi có US19–US20 |
| R-15 | E2E 5 bước | Theo `test-scenarios.md` mục 3 | 10, 6, 6 → 5 (bước 5 chặn) | KT-30 | |

## 3. Phân quyền

| # | Ca | Mong đợi | Liên kết | Kết quả |
|---|---|---|---|---|
| R-16 | `staff` gọi `POST /users` | 403 | UI-06 | |
| R-17 | `customer` đọc đơn của `customer2` | 404; `approve` bằng token `customer` 403 | UI-13 | |
| R-18 | `driver` mở chuyến của tài xế khác | 404 | UI-14 | |
| R-19 | `staff` gọi báo cáo | 403 | UI-15 | |
| R-20 | Tài khoản bị khóa | Đăng nhập thất bại; token cũ mất hiệu lực | UI-04, KT-01 | |

## 4. Quy tắc sửa lỗi → chạy lại

| Vùng vừa sửa | Chạy lại tối thiểu |
|---|---|
| Nhập kho / xác nhận | R-04, R-11, R-13, R-15 |
| Giữ chỗ, hủy | R-05, R-06, R-07, R-15 |
| Lấy hàng / bàn giao / vận chuyển | R-08, R-09, R-15 |
| Chuyển ô / vị trí | R-10, R-11, R-13 |
| Phân quyền, tài khoản | R-16–R-20 |
| Kiểm kê / điều chỉnh | R-14, R-13, R-15 |
| Schema hoặc cấu hình | Toàn bộ R-01–R-15 |

Ca UI trong `docs/test/ui/regression.md` do Đăng chạy; kết quả gộp vào `execution-report.md` theo từng loại.
