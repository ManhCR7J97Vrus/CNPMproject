# Dữ liệu kiểm thử

Chỉ dùng trên CSDL thử riêng (xem `test-plan.md`, mục 4).
## 1. Nguyên tắc

- Mỗi ca ghi tồn dùng SKU mới, tiền tố `KT-` kèm ngày và số thứ tự, ví dụ `KT-1213-01`, để không đụng 15 SKU của dump.
- Tồn đầu bằng 0 cho SKU mới. Số đầu kỳ của các SKU trong dump chỉ dùng để đọc (lọc, tra cứu, báo cáo), không thay đổi.
- Sau mỗi lượt chạy tích hợp, dựng lại schema thử từ dump. Test tích hợp tạo SKU `IT-…`, ô và tài khoản mới và không tự dọn.
- Ngày dùng cố định: 21/11/2026 (ngày của `AdjustableClock` trong test tích hợp). Với ca E2E làm tay, ghi ngày thật trong cột ghi chú.

## 2. Tài khoản

Tài khoản mẫu do Compose tạo khi `WAREHOUSE_DEMO=true`: `demo_admin` (tên có thể là `admin` khi chạy test tích hợp, vì `WAREHOUSE_ADMIN_USERNAME` mặc định `admin`), `manager`, `staff`, `customer`, `customer2`, `driver`. Mật khẩu lấy từ `WAREHOUSE_ADMIN_PASSWORD`.

## 3. Bộ dữ liệu

| Mã | Mục đích | Tạo như thế nào | Giá trị cố định | Dùng cho |
|---|---|---|---|---|
| DS-01 | SKU nền, tồn đầu 0 | `POST /products` (manager), `storageCondition` khớp ô, `hasExpiry=false` | `skuCode=KT-<ngày>-01`, `minStock=0` | KT-09, KT-30 |
| DS-02 | Lô có hạn dùng | SKU `hasExpiry=true`, `expiryAlertDays=7`; nhận hai lô A, B | A: nhập 8, hạn = ngày test; B: nhập 10, hạn = ngày test + 7. Thêm lô X: nhập 100, hạn = ngày test − 1 (đã hết hạn); lô Y: nhập 2, hạn = ngày test + 8 (ngoài cửa sổ cảnh báo) | KT-18, KT-14 |
| DS-03 | Lô không hạn (FIFO) | SKU `hasExpiry=false`; nhập `EARLY` 5, đổi giờ, nhập `A-LATE` 5 | Đơn 4 phải lấy `EARLY` trước | KT-18 |
| DS-04 | Ô khóa | `POST /locations` ô A, B không khóa; sau đó `PUT /locations/{id}` đặt `locked=true` cho B | Phiếu nhập hai dòng (A: 5, B: 3) phải bị từ chối cả hai dòng; tồn A và B không đổi, không có bút toán | KT-10 |
| DS-05 | Hai đơn cạnh tranh | Nhập 10 vào ô A; tạo hai đơn xuất 8 của `customer`; gọi `approve` đồng thời | Một 200, một 409; giữ = 8; đơn thua ở trạng thái REQUESTED | KT-20 |
| DS-06 | Số đếm lệch | Tồn 10, không giữ; kiểm kê nhập 8 (và các biến thể: 10, 0, trống, 3 khi đang giữ 8) | Thiếu 2 → một bút toán −2; bằng 10 → không bút toán; 0 khác trống | KT-28, KT-29 — chặn |
| DS-07 | Đối soát kỳ | Nhập 20 (23:59:59 ngày trước), nhập 2 (00:00:00 ngày test), chuyển 4 giữa hai ô, nhập 5 (ngày sau) | Báo cáo đúng một ngày: đầu 20, nhập 2, điều chỉnh ròng 0, cuối 22 | KT-16 |
| DS-08 | Phân quyền đơn | `customer` tạo đơn 3; `customer2` đọc | `customer2` nhận 404 và không thấy đơn trong danh sách | KT-17, KT-27 |
| DS-09 | Tài xế đúng chuyến | Manager gán đơn PACKED cho `driver`; tạo chuyến thứ hai cho tài xế khác | `driver` chỉ thấy chuyến của mình; mở chuyến kia nhận 404 | KT-25 |

## 4. Số liệu E2E mẫu (kịch bản chung)

Nhập 10 → giữ 4 → hủy → đơn 4 → bàn giao → (kiểm kê −1). Kỳ vọng: 10/0/10, 10/4/6, 10/0/10, 6/0/6, 5/0/5. Báo cáo: 0 + 10 − 4 − 1 = 5.

## 5. Ghi chú về dump `backupdata.sql`

- 13 bảng, 15 SKU (ví dụ `MI-HH-001`, `SUA-VM-001`, `BO-DL-001`), tài khoản `admin` giữ mật khẩu cũ.
- File có lệnh xóa bảng. Chỉ nạp vào schema thử trống hoặc schema thử cần dựng lại.
- Dump chưa có bảng kiểm kê. Khi Thành bàn giao schema, cập nhật mục DS-06 và chạy thử nâng cấp trên bản sao.
