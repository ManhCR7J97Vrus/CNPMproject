# Biên bản đối soát tồn kho ngày 12/12/2026

Bản thử dựa trên commit `8662d2c` và các thay đổi cục bộ chuẩn bị cho `codex/stocktake-db-ui`. Dùng Java 17, MySQL 8.4.13, Docker Compose và Chrome headless trên máy cục bộ. Hai volume riêng khởi tạo từ dữ liệu mẫu của repo. Kết quả dưới đây chưa có xác nhận chéo của nhóm.

Nhánh `feat/stocktake-db-ui` chỉ xuất bản tài liệu và ảnh. Các sửa mã nguồn, bộ lọc hạn dùng, sửa CSV, SQL kiểm kê và script kiểm thử của bản thử chưa được commit. Các kết quả dưới đây là biên bản của bản phát triển cục bộ, chưa chứng minh chức năng mới đã có trên main hoặc nhánh tài liệu.

## Kết quả trên MySQL và API thật

| Mã | Phép thử | Kết quả |
|---|---|---|
| DB01 | Khởi tạo volume rỗng theo Compose và nâng cấp một volume có 13 bảng. Chạy lại migration trên bản nâng cấp. | Cả hai có 15 bảng, 1 view, 33 khóa ngoại. Tổng số dư giữ nguyên 2.894, trong đó giữ chỗ 270. |
| DB02 | Tạo phiếu trong giao dịch thử rồi rollback | Chặn 7 trường hợp gồm trùng ô đang mở, trùng lô, số đếm dưới lượng giữ, thiếu lý do lệch, sai ô trên phiếu, sai cặp lô/ô, hủy thiếu lý do. Cho tạo phiếu mới sau khi duyệt hoặc hủy. Sau rollback còn 0 phiếu thử. |
| US06 | Lọc MI2509-A, ô A-01-01, SKU, hạn dùng hai đầu bằng 30/04/2027 | Tồn 500, giữ 60, khả dụng 440. Cắt hạn đến 29/04 loại lô này. Lô KG2509-A không có hạn bị loại khi lọc theo ngày. Khoảng ngày đảo ngược trả 400. |
| US21 | Chuyển 10 đơn vị MI2509-A từ A-01-01 sang A-01-02 rồi trả lại | Sau chuyển hai ô lần lượt 490 và 10. Tổng lô 500, sau hoàn chuyển ô đầu 500. Ô đích khóa trả 422. Chuyển 441 khi chỉ có 440 khả dụng trả 409. |
| US22 | So API với SQL theo ngưỡng từng SKU ngày 12/12/2026 | 3 lô hết hạn SCH2610-A, SUA2611-A, BQ2509-A. Lô SUA2611-B cận hạn 20/12 trong ngưỡng 10 ngày. 9 SKU dưới ngưỡng, danh sách khớp. |
| US23 | Kỳ 01/09–30/11/2026, tất cả kho | CSV và JSON khớp cả 9 SKU có biến động. Tồn cuối từng SKU khớp số dư. Tổng 0 + 3.200 − 300 − 6 = 2.894. |
| US23 | Lọc kho và SKU của MI2509-A trong tháng 10/2026 | Tồn đầu 600, nhập 0, xuất 100, điều chỉnh 0, cuối 500. |
| US24 | Quản lý đọc lịch sử lô, nhân viên thử xem lịch sử và báo cáo | Thấy IN, OUT, RESERVE, thời điểm và người ghi. Có mã chuyển mới trong lịch sử sau giao dịch. Nhân viên nhận 403 với cả hai API giới hạn. |

Chứng từ chuyển thử `DC-e609e1491b61422b80f23e00` và chuyển trả `DC-34fa46562cc34461ac664606` đã được tạo trên bản thử. Truy vấn đối soát cục bộ không phát hiện chênh lệch giữa sổ biến động và tồn thực theo từng lô, từng ô trước và sau chuyển. Không có dòng tồn âm hoặc giữ vượt tồn. Bút toán −6 đã có sẵn trong dump, không phát sinh từ giao diện kiểm kê. Các môi trường và volume thử đã được dọn sau khi ghi kết quả.

Các SKU dưới ngưỡng tại ngày kiểm tra gồm BQ-CS-001, CF-G7-001, CV-DL-001, DG-BH-001, GAO-ST-001, NR-SL-001, SCH-VM-001, TOM-DL-001 và YK-YL-001. Kết quả cảnh báo thay đổi theo ngày chạy.

## Kiểm thử tự động

| Bộ test | Đạt | Thất bại / lỗi / bỏ qua |
|---|---:|---:|
| InventoryServiceTest | 8 | 0 / 0 / 0 |
| StockAlertTest | 6 | 0 / 0 / 0 |
| StockTransferTest | 6 | 0 / 0 / 0 |
| ReportServiceTest | 5 | 0 / 0 / 0 |
| WarehouseRulesTest | 7 | 0 / 0 / 0 |
| **Tổng** | **32** | **0 / 0 / 0** |

Chrome chạy với máy chủ thật đã kiểm tra bộ lọc hạn dùng, tải CSV sau khi nhập sai kỳ báo cáo và thông báo chưa có API kiểm kê. Sau đó chỉ các phản hồi `/api/v1/stocktakes` được mô phỏng. Trang tạo phiếu bỏ qua ô khóa, nhân viên nhập số đếm, chặn đếm dưới lượng giữ, yêu cầu lý do khi chênh, gửi đúng mã dòng. Quản lý duyệt hoặc hủy, khách hàng được chuyển về trang tổng quan.

**Chưa nghiệm thu US19–US20 trên máy chủ.** Cần kiểm tra lại phân quyền phía máy chủ, khóa giao dịch, xử lý đồng thời, duyệt lặp và ghi sổ sau khi ghép API. Bộ WarehouseWorkflowTest cũ yêu cầu vai trò supplier và dispatcher ngoài schema hiện tại. Kết quả ở trên chỉ tính 5 bộ unit test cùng các phép thử riêng đã mô tả.

### Ảnh đối chiếu trên Chrome

[Tồn kho với API thật](inventory-live.png) · [Nhân viên nhập số đếm với API mô phỏng](stocktake-mock.png) · [Quản lý xem xét phiếu với API mô phỏng](review-mock.png)

## Điều kiện chạy lại sau tích hợp

Nhóm cần có mã nguồn, SQL và script kiểm thử tương ứng với bản phát triển trước khi tái hiện đầy đủ kết quả. Phần mã này đang được giữ cục bộ, chưa nằm trong commit tài liệu. Chỉ clone nhánh tài liệu sẽ có hệ thống gốc cùng hồ sơ thiết kế và ảnh.

Sau khi tích hợp, dùng môi trường MySQL thử riêng với dump gốc, kiểm tra cài mới và nâng cấp dữ liệu cũ. Chạy các bộ unit test đã liệt kê, rồi kiểm tra API, CSV và trình duyệt. Các bộ test của bản gốc chưa có hai ca mới cho bộ lọc hạn dùng. Phải ghi SHA, ngày chạy và kết quả mới khi nghiệm thu.

Dùng [kịch bản kiểm kê thật](stocktake-api.md#ca-kiểm-tra-chung-sau-khi-ghép) để xác nhận toàn bộ luồng sau khi Mạnh hoàn thành backend. Các ảnh có chữ mô phỏng chỉ minh họa tương tác của giao diện.
