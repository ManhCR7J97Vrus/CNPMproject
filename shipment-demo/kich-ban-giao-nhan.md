# Kịch bản giao nhận

Bước nào cũng có ảnh trong [`evidence/`](evidence/). Từ bước duyệt trở đi do tài khoản Quản lý kho thực hiện.

## 1. Phân công tài xế, bàn giao thành công

Đơn `DX-8553a3fa351647f59ed398e7`: 20 Dầu ăn Neptune 1L (`DAU-NA-001`), lô `DAU2508-B`, hạn giao 15/12 14:34.

`NEW → APPROVED → PICKING → PACKED → HANDED_OVER`. Ảnh: `b01`–`b10` (tạo đơn, duyệt, lấy hàng, đóng gói, phân công Viettel Post + Nguyễn Hữu Sơn, nhập người nhận, đã bàn giao).

| Thời điểm | Tồn thực | Đã giữ | Khả dụng | Ảnh |
|---|---|---|---|---|
| Sau duyệt | 250 | 70 (từ 50) | 180 | `b06` |
| Sau bàn giao | 230 | 50 | 180 | `d02` |

Bàn giao trừ tồn thực và số giữ cùng 20, khả dụng không đổi. Khớp `StockLedger.dispatch` (`release` rồi ghi `OUT`).

## 2. Trùng lịch tài xế — chưa hỗ trợ

Cùng tài xế Nguyễn Hữu Sơn nhận ba chuyến, hệ thống không chặn. Ảnh: `c01`, `c02`.

| Vận đơn | Đơn | Hạn giao |
|---|---|---|
| `VTP-20261213-01` | `DX-16846a6d39d24436ae078538` | 15/12 13:52 |
| `VTP-20261213-02` | `DX-76daeddcc45747f498fd1f92` | 15/12 14:06 |
| `VTP-20261213-03` | `DX-8553a3fa351647f59ed398e7` | 15/12 14:34 |

Nguyên nhân: `ShipmentServiceImpl.create` chỉ kiểm tra chuyến của đơn, không kiểm tra chuyến của tài xế. Entity `Shipment` cũng không có giờ dự kiến để xác định "trùng".

## 3. Hủy trước bàn giao — hỗ trợ

Đơn `DX-8d33096de42542cf8333ab8c`: 10 thùng Mì Hảo Hảo, hủy với lý do "Bên khách hàng ko cần nữa". Ảnh: `d01`–`d05`.

| | Tổng giữ | Tổng cấp được | Hảo Hảo giữ / khả dụng |
|---|---|---|---|
| Sau khi giữ | 220 | 1.910 | 10 / 430 |
| Sau khi hủy | 210 | 1.920 | 0 / 440 |

Tồn thực giữ nguyên 2.780. Khách không tự hủy được; chỉ `MANAGER` hủy. Sau `HANDED_OVER` không hủy được.

**Cần kiểm chứng:** `cancelOrder` không đổi trạng thái chuyến. Hủy đơn `PACKED` đã có chuyến `ASSIGNED` có thể để chuyến còn hiện cho tài xế.

## 4. Nhận trễ — chưa hỗ trợ

Ngày 13/12, đơn `PX-2026-0009` hạn giao 19/11 vẫn chỉ hiện "Đã bàn giao", không cảnh báo. Ảnh: `e01`.

`ShipmentStatus.LATE` có trong enum và nhãn giao diện nhưng không mã nào gán. `ShipmentController` chỉ có `GET` và `POST`, không có tác vụ so hạn giao.

## 5. Hoàn hàng, khách từ chối — chưa hỗ trợ

Form bàn giao chỉ có tên người nhận (ảnh `b10`).

- `REFUSED` có trong enum nhưng không mã nào gán; `MovementType` không có `RETURN`.
- `deliveredAt` không được ghi ở đâu; `DRIVER` chỉ đọc, không xác nhận giao hay từ chối được.
- Nhánh phân công lại sau `LATE`/`REFUSED` trong `create` không đến được: cần đơn `PACKED`, nhưng bàn giao đã chuyển đơn sang `HANDED_OVER`.

## Đề xuất

| Ưu tiên | Việc |
|---|---|
| Cao | Thêm giờ dự kiến cho chuyến, từ chối tạo chuyến khi tài xế có chuyến `ASSIGNED` chồng giờ |
| Cao | Hủy đơn thì đóng chuyến `ASSIGNED` của đơn |
| Trung bình | `PATCH /shipments/{id}/deliver` và `/refuse` cho `DRIVER`, ghi `deliveredAt` |
| Trung bình | Tác vụ định kỳ gán `LATE`, hiện nhãn đỏ trên danh sách |
| Thấp | `MovementType.RETURN` và màn nhập lại kho hàng hoàn |
