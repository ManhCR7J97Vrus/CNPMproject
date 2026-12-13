# Giao nhận — thử nghiệm và Activity Diagram

**Chu Văn Hào.** Tiêu chí 6 (Activity), 8, 14, 15. Ngày thử 13/12/2026 trên bản chạy `http://localhost:8090`. Nhánh `docs/shipment-demo`.

Đã thử 5 nhánh giao nhận trên bản đang chạy, đối chiếu số thực, số giữ với mã nguồn và vẽ sơ đồ 4 làn. Ảnh minh chứng nằm trong [`evidence/`](evidence/).

| Việc cần làm | Tài liệu |
|---|---|
| Kết quả từng nhánh, số liệu đối chiếu, nguyên nhân, đề xuất | [Kịch bản giao nhận](kich-ban-giao-nhan.md) |
| Sơ đồ vector | [`activity-diagram.svg`](activity-diagram.svg) |

## Trạng thái

| Nhánh | Kết quả |
|---|---|
| Phân công tài xế, bàn giao | Hỗ trợ |
| Tài xế trùng lịch | **Chưa hỗ trợ**, hệ thống không kiểm tra |
| Hủy trước bàn giao | Hỗ trợ, số giữ trả đúng |
| Nhận trễ | **Chưa hỗ trợ** |
| Hoàn hàng, khách từ chối | **Chưa hỗ trợ** |

## Activity Diagram

![Activity Diagram bốn làn: khách hàng, nhân viên, quản lý, tài xế](activity-diagram.png)

Nét liền là nhánh đã có. Nét đứt đỏ là nhánh chưa hỗ trợ. Bảy điểm quyết định: đủ hàng, hủy, lô hợp lệ, trùng lịch, đủ điều kiện bàn giao, giao đúng hạn, khách nhận hàng. Quyền từng làn theo `@PreAuthorize`: khách tạo đơn; `STAFF`/`MANAGER` lấy hàng, đóng gói, bàn giao; chỉ `MANAGER` duyệt, hủy, tạo chuyến; `DRIVER` chỉ xem chuyến của mình.

## Còn thiếu

- Ảnh màn **Truy vết lô** (`DAU2508-B`, `MI2509-A`) để xác nhận bút toán `RESERVE`, `RELEASE`, `OUT`. Hiện chỉ xác nhận qua mã nguồn.
- Chưa chạy thử hủy đơn khi đã có chuyến `ASSIGNED` (xem mục 3 của kịch bản).
