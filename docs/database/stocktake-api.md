# US19–US20 | Giao tiếp giữa giao diện và backend

**Trạng thái** — Nhánh này bàn giao đặc tả và ảnh thiết kế. Kiều Tiến Mạnh phụ trách triển khai backend trên MySQL. SQL và giao diện đã được thử ở bản phát triển cục bộ, mã nguồn chưa được đưa lên nhánh tài liệu. Các ví dụ sau là hợp đồng đề xuất cho lần tích hợp.

## Thiết kế dữ liệu bàn giao

Các ID dùng INT UNSIGNED để tương thích bảng gốc. Số lượng dùng INT không âm, giới hạn 2.147.483.647. Khóa ngoại giữ lịch sử bằng cách từ chối xóa bản ghi cha đang được tham chiếu.

| Bảng | Các trường chính | Ràng buộc đề xuất |
|---|---|---|
| stocktakes | stocktake_id, reference_no, location_id, status, snapshot_at, created_by, counted_by, counted_at, reviewed_by, reviewed_at, review_reason | Khóa chính stocktake_id. reference_no duy nhất. Các cột tài khoản trỏ users, location_id trỏ locations. |
| stocktake_lines | line_id, stocktake_id, location_id, batch_id, expected_qty, reserved_qty, counted_qty, reason | Mỗi phiếu có tối đa một dòng cho mỗi lô. Cặp stocktake_id/location_id trỏ phiếu, cặp batch_id/location_id trỏ inventory. |

Mã phiếu dài tối đa 30 ký tự, lý do dài tối đa 255 ký tự. status nhận COUNTING, SUBMITTED, APPROVED hoặc CANCELLED. Phiếu có cột sinh open_location_id bằng location_id ở hai trạng thái đầu, NULL ở hai trạng thái cuối. Khóa duy nhất trên cột này chặn hai phiếu mở cùng ô.

Tồn sổ phải từ lượng giữ chỗ trở lên. Số đếm có thể NULL trước khi gửi, sau khi có giá trị phải từ lượng giữ chỗ trở lên. Chênh lệch cần lý do có nội dung. Người đếm và thời điểm đếm đi cùng nhau khi gửi. Người xử lý và thời điểm xử lý bắt buộc với APPROVED hoặc CANCELLED. Hủy cần lý do. Backend vẫn cần kiểm soát chuyển trạng thái và ghi sổ trong giao dịch.

## API đề xuất

Mỗi phiếu kiểm một ô và có nhiều dòng lô. Các đường dẫn dưới đây bắt đầu bằng `/api/v1/stocktakes`. Dùng Bearer token như API tồn kho. Trả JSON trực tiếp, thời gian ISO theo cùng quy ước với lịch sử biến động. Máy chủ xác định tài khoản và quyền từ phiên đăng nhập.

| Phương thức và hậu tố | Vai trò | Đầu vào và kết quả |
|---|---|---|
| GET tại đường dẫn gốc | MANAGER, STAFF | Mảng phiếu, mới nhất trước. Có thể bỏ mảng items trên danh sách. |
| GET /{id} | MANAGER, STAFF | Chi tiết có đủ items, gồm cả dòng chưa đếm. |
| POST tại đường dẫn gốc | MANAGER | `{"locationId":1}` tạo phiếu COUNTING và trả ít nhất trường id. |
| POST /{id}/count | MANAGER, STAFF | `{"items":[{"itemId":17,"countedQty":8,"reason":"Hàng hỏng"}]}` nộp toàn bộ dòng, chuyển sang SUBMITTED. |
| POST /{id}/approve | MANAGER | `{"reason":null}` hoặc ghi chú duyệt. Chỉ duyệt SUBMITTED. Chuyển sang APPROVED. |
| POST /{id}/cancel | MANAGER | `{"reason":"Chọn sai ô"}` hủy COUNTING hoặc SUBMITTED, chuyển sang CANCELLED. |

Ví dụ phản hồi GET chi tiết khi chưa gửi số đếm

```json
{
  "id": 41, "referenceNo": "KK-TEST-41", "status": "COUNTING",
  "locationId": 1, "locationCode": "A-01-01", "warehouseName": "Kho trung tâm",
  "snapshotAt": "2026-12-12T08:00:00", "createdBy": "manager",
  "countedBy": null, "countedAt": null, "reviewedBy": null, "reviewedAt": null,
  "reviewReason": null,
  "items": [
    {"id": 17, "skuCode": "TEST", "batchNo": "TEST-01",
     "expectedQty": 10, "reservedQty": 2, "countedQty": null, "reason": null}
  ]
}
```

Trường `items[].id` là `stocktake_lines.line_id`. Tên người hiển thị lấy từ bảng users. Sau thao tác đếm, duyệt hoặc hủy, giao diện đọc lại GET chi tiết. Phản hồi lỗi dùng cấu trúc `{"error":{"code":"INVALID_STATE","message":"Phiếu đã được xử lý"}}`. Danh sách trả 404 hoặc 501 sẽ hiển thị thông báo máy chủ chưa hỗ trợ.

## Các điều kiện cần kiểm tra phía máy chủ

1. Khi tạo, chốt số dư dưới khóa giao dịch, kiểm tra ô hoạt động, chưa khóa và có dòng tồn. Ghi phiếu và các dòng trong cùng giao dịch. Khóa duy nhất `open_location_id` chống hai phiếu mở cùng ô. Dùng mã chứng từ duy nhất, dài tối đa 30 ký tự, tránh trùng cả mã KK cũ trong sổ.
2. Trong lúc COUNTING hoặc SUBMITTED, chặn giao dịch làm thay đổi số dư tại ô, gồm chuyển vào, chuyển ra, nhập, giữ, xuất và trả giữ. Cần kiểm tra trên các đường ghi tồn hiện có. Hai bảng mới không tự khóa nghiệp vụ. Giữ độc lập khóa thủ công của vị trí.
3. Đếm đủ từng dòng đúng một lần, số nguyên từ lượng giữ chỗ đến 2.147.483.647. Không nhận dòng phiếu khác. Mọi chênh lệch phải có lý do đã loại khoảng trắng. Nếu giữ chỗ xung đột, hủy phiếu trước khi xử lý giữ và kiểm lại.
4. Khi duyệt, khóa phiếu và số dư, kiểm tra lại tồn thực và lượng giữ so với mốc chốt. Chỉ quản lý có quyền duyệt. Với mỗi dòng khác biệt, dùng `StockLedger.adjust` cùng mã phiếu và lý do. Lưu người duyệt, thời điểm, trạng thái và biến động trong cùng giao dịch. Duyệt lặp hoặc đồng thời chỉ tạo một lần điều chỉnh. Chênh lệch 0 không sinh biến động.
5. Hủy phải có lý do, không ghi biến động. Duyệt hoặc hủy thì giải phóng khóa kiểm kê. Trả 400 khi dữ liệu không hợp lệ, 403 khi sai quyền, 409 khi xung đột và 422 khi ô khóa. Kiểm tra quyền trên API kể cả khi UI đã ẩn nút.

## Ca kiểm tra chung sau khi ghép

- **Mạnh và Đăng** kiểm một ô có hai lô. Lô đầu 10 đơn vị, đang giữ 2, đếm 8. Lô sau 5 đơn vị, giữ 0, đếm 5. Trước duyệt tồn vẫn là 15. Sau duyệt tồn là 13 và có đúng một dòng ADJUST −2. Duyệt lại vẫn là 13. Kiểm tra trường hợp đếm 1 ở lô đầu bị chặn.
- **Hào** thử bàn giao đơn đang dùng ô bị kiểm kê, kiểm tra lại sau khi hủy phiếu. **Hồng Anh** chạy lại cả nâng cấp và cài mới. Đây là các bước bàn giao chưa có xác nhận của thành viên.
- Việc duyệt hủy hàng hỏng hoặc chuyển hàng sang ô cách ly có quy trình riêng nếu nhóm yêu cầu. Ghi lý do hỏng trong dòng chênh lệch chỉ giải trình kiểm kê. Cần xác nhận thêm quy trình xử lý hàng hỏng trước khi chốt toàn bộ US20.
