# BUSINESS RULES – QUY TẮC NGHIỆP VỤ

Phiên bản rà soát: bbb37510be26d657006dc78237d41dad9b014672. Quy tắc yêu cầu đề xuất, không mặc định đã thực thi.

| Mã | Quy tắc | US |
|---|---|---|
| BR01 | Chỉ thực hiện thao tác thuộc quyền được cấp. | US02 |
| BR02 | Tài khoản khóa không đăng nhập được. | US02 |
| BR03 | Khách chỉ truy cập đơn của mình. | US10 |
| BR04 | Tài xế chỉ truy cập chuyến được phân công. | US16 |
| BR05 | SKU có mã duy nhất. | US04 |
| BR06 | Hàng lưu tại vị trí hợp lệ. | US05 |
| BR07 | Không nhận/chuyển hàng vào ô khóa hoặc sai điều kiện. | US05,07,21 |
| BR08 | Tồn theo SKU, lô, vị trí. | US06 |
| BR09 | Số lượng phải hợp lệ; trường yêu cầu dương không nhận 0 hoặc âm. | US07 |
| BR10 | Chỉ cập nhật tồn nhập khi MANAGER xác nhận hợp lệ. | US08 |
| BR11 | Xác nhận lặp không tăng tồn nhiều lần. | US08 |
| BR12 | Nhập kho có lịch sử truy vết. | US08,24 |
| BR13 | Giữ chỗ không vượt tồn đủ điều kiện. | US11 |
| BR14 | Duyệt lặp không giữ thêm tồn. | US11 |
| BR15 | Không cấp phát lô hết hạn/hỏng/không đủ điều kiện. | US12 |
| BR16 | FEFO ưu tiên hạn gần nhất trong lô đủ điều kiện. | US13 |
| BR17 | FIFO ưu tiên nhập trước trong lô đủ điều kiện. | US13 |
| BR18 | Lấy và đóng gói phù hợp lô, ô, lượng đã phân bổ. | US15 |
| BR19 | Xuất không làm tồn âm. | US17 |
| BR20 | Bàn giao lặp không giảm tồn nhiều lần. | US17 |
| BR21 | Hủy hợp lệ trước xuất giải phóng đúng phần giữ; hàng đã lấy phải xử lý trả hàng theo chính sách. | US18 |
| BR22 | Chuyển trạng thái giao nhận hợp lệ. | US17–18 |
| BR23 | Ghi nhận hủy, nhận trễ, không nhận. | US18 |
| BR24 | Chênh lệch = số đếm trừ tồn sổ lúc chốt. | US19 |
| BR25 | Điều chỉnh do người có thẩm quyền duyệt. | US20 |
| BR26 | Điều chỉnh có lý do, lịch sử. | US20 |
| BR27 | Hàng hỏng bị loại khỏi lượng đủ điều kiện xuất. | US12,20 |
| BR28 | Điều chuyển nội bộ bảo toàn tổng tồn. | US21 |
| BR29 | Cảnh báo tồn thấp theo ngưỡng. | US22 |
| BR30 | Cảnh báo cận hạn theo hạn và ngưỡng. | US22 |
| BR31 | Báo cáo nhất quán giao dịch trong kỳ. | US23 |
| BR32 | Truy vết các biến động quan trọng. | US24 |
| BR33 | Đồng thời không gây ghi trùng, tồn âm, giữ vượt tồn. | US25 |

## Thiết kế kiểm kê (chưa triển khai tại mốc này)

Theo [đặc tả](../database/stocktake-api.md): mỗi ô tối đa một phiếu mở; lưu tồn chốt và lượng giữ; đếm đủ dòng, nguyên không âm và không dưới lượng giữ; chênh lệch có lý do; bảo vệ ô đang kiểm kê; MANAGER lập/duyệt/hủy, STAFF hoặc MANAGER ghi đếm; chỉ duyệt SUBMITTED, không ghi ADJUST lặp; hủy không đổi tồn.

## Vấn đề cần xác nhận

OQ01 chính sách FIFO/FEFO; OQ02 công thức khả dụng; OQ03 thời điểm ghi xuất; OQ04 trả hàng, nhận trễ; OQ05 khóa kiểm kê; OQ06 quyền duyệt; OQ07 ngưỡng; OQ08 lô cùng hạn; OQ09 phụ thuộc US16–17; OQ10 cách ly/xử lý hàng hỏng.

Các quy tắc mới là đề xuất, chờ nhóm xác nhận; không suy từ mã nguồn ra kết quả kiểm thử.
