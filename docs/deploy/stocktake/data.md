# US19–US20 • Dữ liệu của một lần kiểm kê

Kiều Tiến Mạnh phụ trách backend. Nguyễn Xuân Thành phụ trách SQL, ERD và giao diện. Mốc đối chiếu [bbb3751](https://github.com/ManhCR7J97Vrus/CNPMproject/tree/bbb3751) có 13 bảng. Hai bảng dưới đây thuộc [thiết kế của Thành](../../database/stocktake-api.md). Cần kiểm tra bản SQL thực tế trước khi tích hợp.

## Đọc một phiếu

Phiếu KK-041 tại ô A-01-01 có hai dòng. Mỗi dòng định danh bằng line_id. Lô xác định SKU qua batches.product_id. Tất cả số liệu trong ví dụ đều giả định.

| Dòng | Lô | Tồn chốt | Đã giữ | Đếm | Lệch | Sau duyệt | Khả dụng theo số học |
|---|---|---:|---:|---:|---:|---:|---:|
| 17 | MI-A | 10 | 2 | 8 | −2 | 8 | 6 |
| 18 | MI-B | 5 | 0 | 5 | 0 | 5 | 5 |
| Tổng | | 15 | 2 | 13 | −2 | 13 | 11 |

Trước khi duyệt, tồn vẫn là 15. Dòng 17 sinh một ADJUST giảm 2. Dòng 18 giữ nguyên. Tồn có thể cấp cho đơn còn phụ thuộc hạn dùng, tình trạng lô và điều kiện ô.

## Hợp đồng hai bảng

| Bảng | Trường | Ràng buộc cần đối chiếu với SQL |
|---|---|---|
| stocktakes | stocktake_id, reference_no, location_id | Khóa chính, mã duy nhất tối đa 30 ký tự, ô tồn tại. Tránh trùng mã KK lịch sử trong sổ. |
| stocktakes | status, open_location_id | Cột sinh nhận location_id khi COUNTING hoặc SUBMITTED, NULL khi kết thúc. Chỉ mục duy nhất chặn hai phiếu mở cùng ô. |
| stocktakes | snapshot_at, created_by | Chốt bằng giờ máy chủ và người đăng nhập. |
| stocktakes | counted_by, counted_at | Cùng được ghi khi nộp đủ số đếm. |
| stocktakes | reviewed_by, reviewed_at, review_reason | Người và giờ bắt buộc khi duyệt hoặc hủy. Hủy cần lý do. |
| stocktake_lines | line_id, stocktake_id, location_id, batch_id | Mỗi lô xuất hiện một lần trong phiếu. Khóa ghép nối đúng phiếu–ô và lô–ô tồn kho. |
| stocktake_lines | expected_qty, reserved_qty, counted_qty, reason | Tồn chốt ≥ giữ ≥ 0. NULL là chưa đếm. 0 hợp lệ nếu giữ bằng 0. Dòng lệch cần lý do sau khi bỏ khoảng trắng. |

ID theo INT UNSIGNED, ánh xạ Long. Số lượng nguyên từ 0 đến 2.147.483.647. StockLedger dùng BigDecimal nên kiểm tra giá trị nguyên và miền trước khi chuyển kiểu. Lý do tối đa 255 ký tự. Giữ khóa ngoại bảo vệ lịch sử. Xem [danh sách khóa ghép](../../database/foreign-keys.md).

## Trước khi ghép

1. Thành cung cấp phiên bản SQL và UI tương ứng. So tên, kiểu, khả năng nhận NULL, khóa duy nhất và các khóa ngoại với bảng trên.
2. Xác minh cách giữ dòng inventory khi số lượng về 0. Khóa ngoại lịch sử có thể chặn thao tác xóa dòng. Kiểm tra cả trường hợp phát sinh lô mới ở ô đang đếm.
3. Thống nhất cách xử lý hàng hỏng và lý do duyệt. Nếu cần cách ly hoặc hủy vật lý, nhóm phải đặc tả thêm quyền, nơi nhận và bút toán để tránh trừ hai lần.
4. Khi được phép thử, đối chiếu khởi tạo mới và nâng cấp trên hai CSDL thử tách biệt. Số tồn, giữ chỗ và chứng từ cũ phải khớp trước và sau nâng cấp. Đối chiếu [biên bản của Thành](../../database/verification.md) trên đúng phiên bản.

[Hợp đồng HTTP](api.md) · [Quy tắc giao dịch](transactions.md) · [Mục lục](README.md)
