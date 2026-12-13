# US19 • Từ màn hình kiểm kê đến phiếu chờ duyệt

Đây là hợp đồng dự kiến cho UI của Thành và backend của Mạnh. Các URL kiểm kê chưa hoạt động tại bbb3751. Ví dụ dùng dữ liệu giả. Đường dẫn gốc là `/api/v1/stocktakes`. Mọi yêu cầu cần Bearer token. Lấy tài khoản từ phiên đã xác thực. Dùng quy ước thời gian ISO của lịch sử biến động.

## Sáu thao tác

| HTTP và đường dẫn tương đối | Quyền | Đầu vào | Kết quả cần có |
|---|---|---|---|
| GET gốc | MANAGER, STAFF | Không có body | Mảng phiếu mới nhất trước, có thể lược items |
| GET /{id} | MANAGER, STAFF | ID phiếu | Đầy đủ các dòng, kể cả dòng chưa đếm |
| POST gốc | MANAGER | `{"locationId":1}` | Mở phiếu COUNTING, trả ít nhất id |
| POST /{id}/count | MANAGER, STAFF | Toàn bộ dòng như ví dụ dưới | SUBMITTED, lưu người và giờ đếm |
| POST /{id}/approve | MANAGER | `{"reason":"Đã đối chiếu"}` | APPROVED, cập nhật sổ đúng một lần |
| POST /{id}/cancel | MANAGER | `{"reason":"Chọn sai ô"}` | CANCELLED, giữ nguyên tồn |

Sau thao tác ghi, UI đọc lại chi tiết. Nếu danh sách trả 404 hoặc 501, UI báo chức năng chưa được hỗ trợ. Đối chiếu [mẫu trả về của Thành](../../database/stocktake-api.md). Quy ước đề xuất để thống nhất khi ghép là 201 khi tạo, 200 khi đọc hoặc xử lý thành công, 404 khi ID phiếu chưa tồn tại.

## Ví dụ theo một request

Quản lý mở phiếu 41. Khi nhận GET chi tiết, UI đọc id, referenceNo, status, locationId, locationCode, warehouseName, snapshotAt, createdBy, countedBy, countedAt, reviewedBy, reviewedAt, reviewReason và items. Mỗi item có id, skuCode, batchNo, expectedQty, reservedQty, countedQty và reason.

Nhân viên gửi POST /api/v1/stocktakes/41/count với nội dung minh họa sau.

```json
{
  "items": [
    {"itemId": 17, "countedQty": 8, "reason": "Thiếu hai hộp sau đối chiếu"},
    {"itemId": 18, "countedQty": 5, "reason": null}
  ]
}
```

1. Controller xác thực vai trò và kiểm tra cấu trúc. itemId là ID dòng phiếu, khác với ID lô hay ID tồn.
2. Service khóa phiếu, yêu cầu COUNTING, đối chiếu tập ID gửi lên với toàn bộ dòng thuộc phiếu. Từ chối thiếu, trùng, dư hoặc lẫn dòng phiếu khác.
3. Với từng dòng, kiểm tra số nguyên, giới hạn, lượng giữ và lý do. Máy chủ tự tính chênh lệch từ snapshot. Nếu một dòng sai, từ chối toàn bộ lần nộp.
4. Lưu số đếm, người đếm, thời điểm và SUBMITTED trong cùng giao dịch. GET sau đó phải cho thấy 8 và 5. Tổng tồn chính thức vẫn là 15.

## Quyền và lỗi

[SecurityConfig](../../../warehouse/src/main/java/com/warehouse/config/SecurityConfig.java) yêu cầu xác thực API. Kiểm tra vai trò trên từng thao tác theo [InventoryController](../../../warehouse/src/main/java/com/warehouse/controller/InventoryController.java). ADMIN, CUSTOMER và DRIVER nằm ngoài danh sách được cấp quyền kiểm kê hiện tại.

| HTTP | Ví dụ | Phản hồi UI |
|---|---|---|
| 400 | Đếm âm, thiếu dòng, lý do toàn khoảng trắng | Đánh dấu trường cần sửa |
| 401 | Thiếu hoặc hết hạn token | Yêu cầu đăng nhập lại |
| 403 | STAFF duyệt | Hiển thị thiếu quyền |
| 409 | Phiếu đã xử lý, xung đột giữ chỗ hoặc thay đổi số dư | Đọc lại trạng thái trước khi tiếp tục |
| 422 | Ô khóa thủ công | Hiển thị ô bị khóa |

Ví dụ lỗi theo đặc tả là `{"error":{"code":"INVALID_STATE","message":"Phiếu đã được xử lý"}}`. Nếu đếm dưới mức giữ, hủy phiếu theo quyền, xử lý giữ chỗ rồi kiểm lại. Chốt mã lỗi chi tiết với UI trước khi ghép.

[Quy tắc duyệt](transactions.md) · [Ca kiểm thử](tests.md) · [Mục lục](README.md)
