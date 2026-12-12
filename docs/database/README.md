# Tài liệu tồn kho và kiểm kê của Nhóm 19

Nguyễn Xuân Thành phụ trách thiết kế dữ liệu, giao diện kiểm kê và đối soát US06, US21–24. Nhánh `feat/stocktake-db-ui` bàn giao tài liệu Markdown và ảnh. Cơ sở dữ liệu đang dùng của dự án có 13 bảng cùng view `v_inventory_available`. Hai bảng kiểm kê trong sơ đồ là thiết kế đề xuất cho US19–US20.

[Đặc tả kiểm kê](stocktake-api.md) dành cho Kiều Tiến Mạnh triển khai backend. [Biên bản thử nghiệm](verification.md) ghi kết quả trên bản phát triển cục bộ và phân biệt phần dùng API mô phỏng.

## Sơ đồ dữ liệu

![13 bảng hiện có và 2 bảng kiểm kê đề xuất](erd.svg)

Đầu có vạch là bảng cha, đầu chân quạ là bảng con. Hình tổng quan gộp các khóa ngoại giữa cùng hai bảng thành một đường. Hai bảng màu nâu `stocktakes` và `stocktake_lines` cần được triển khai khi nhóm tích hợp kiểm kê. Xem [danh sách khóa ngoại](foreign-keys.md) để phân biệt từng vai trò và khóa ghép.

| Phạm vi | Sơ đồ |
|---|---|
| Toàn hệ thống, khóa chính và khóa ngoại | [SVG](erd.svg) |
| Danh mục, nhà cung cấp và nhập kho | [SVG](erd-inbound.svg) |
| Xuất kho, khách hàng và giao nhận | [SVG](erd-outbound.svg) |
| Lô, ô, sổ biến động và thiết kế kiểm kê | [SVG](erd-inventory.svg) |

Các hình chi tiết chỉ vẽ quan hệ giữa các bảng xuất hiện trong cùng hình. Schema hiện có chứa 27 khóa ngoại. Thiết kế thêm kiểm kê có tổng cộng 33 khóa ngoại và 15 bảng.

## Các quan hệ cần lưu ý

- [Dump gốc](../../backupdata.sql) chứa 13 bảng cùng view `v_inventory_available`. View chưa tính đầy đủ điều kiện khóa ô và bảo quản của ứng dụng. Đối chiếu khả dụng cần dùng quy tắc nghiệp vụ của API.
- Mỗi cặp `batch_id, location_id` có tối đa một số dư. SKU lấy từ `batches.product_id`. Hai ô của cùng lô có số dư riêng.
- Theo thiết kế, mỗi phiếu kiểm một ô. Phiếu lưu người lập, mốc chốt, trạng thái, người đếm và người xử lý. Dòng phiếu lưu lô, tồn sổ, lượng đã giữ, số đếm và lý do. NULL nghĩa là chưa đếm, 0 là kết quả hợp lệ khi không có giữ chỗ.
- `inventory_movements.reference_no` liên kết logic với số chứng từ nhập, xuất, kiểm kê hoặc chuyển ô tùy loại nghiệp vụ. Không có khóa ngoại vật lý từ cột này đến các loại phiếu. Không dựng lại phiếu kiểm kê chỉ từ mã biến động cũ.
- Thiết kế dòng kiểm kê dùng hai khóa ghép để giữ đúng ô của phiếu và đúng cặp lô/ô trong số dư. Chi tiết nằm trong [đặc tả bàn giao](stocktake-api.md).

## Đối soát nghiệp vụ

Sổ tồn cộng nhập vào ô đích, trừ xuất từ ô nguồn, cộng hoặc trừ điều chỉnh theo hướng. Chuyển nội bộ có hai vế bù nhau. Giữ và trả giữ chỉ ảnh hưởng khả dụng. Tồn cuối bằng tồn đầu cộng nhập, trừ xuất và cộng điều chỉnh ròng.

Đối chiếu từng lô, từng ô với số dư, sau đó so tổng theo SKU với báo cáo JSON và CSV. Nếu dữ liệu có số dư đầu chưa ghi vào sổ, cần tính số dư đó trước khi kết luận sai lệch.

## Khi nhóm tích hợp kiểm kê

Mạnh triển khai API và kiểm soát giao dịch theo đặc tả đã bàn giao. SQL nâng cấp cần được đưa lên cùng thay đổi tích hợp và kiểm tra cả cài mới lẫn dữ liệu có sẵn. README gốc hiện hướng dẫn cách chạy hệ thống 13 bảng.

Đăng kiểm tra giao diện và sai quyền trên API thật. Hào kiểm tra xung đột giữa kiểm kê và giao nhận. Hồng Anh kiểm tra cài đặt và khôi phục trên môi trường nhóm. Các bước kiểm tra chéo này đang chờ xác nhận.
