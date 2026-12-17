# MVP SCOPE – PHẠM VI SẢN PHẨM

Xây dựng phiên bản hệ thống có khả năng quản lý các nghiệp vụ kho hàng thiết yếu, đảm bảo tính nhất quán của dữ liệu, kiểm soát quyền truy cập và hỗ trợ truy xuất lịch sử giao dịch.

## 2. Phạm vi chức năng

| Nhóm | US | Nội dung |
|---|---|---|
| Quản trị | US02 | Xác thực và phân quyền |
| Danh mục | US04 | SKU, danh mục, nhà cung cấp |
| Vị trí | US05 | Kho, khu vực, ô và bảo quản |
| Tồn | US06 | Tra cứu SKU, lô, vị trí |
| Nhập | US07–08 | Lập, nhận, xác nhận, lịch sử |
| Đơn hàng | US10–11 | Tạo, theo dõi, duyệt và giữ chỗ |
| Xuất | US12–13, US15 | Chất lượng, FIFO/FEFO, lấy, đóng gói |
| Giao nhận | US17–18 | Bàn giao, ghi xuất, ngoại lệ |
| Kiểm kê | US19–20 | Kiểm kê, điều chỉnh, xử lý hàng hỏng |
| Báo cáo | US22–24 | Cảnh báo, dashboard, báo cáo, truy vết |

## 3. Chức năng bổ sung – Should Have

US14: hàng chờ theo hạn giao và dịch vụ; US16: phân công vận chuyển và tài xế; US21: điều chuyển lô. Xác nhận phụ thuộc US16 với US17.

## 4. Công việc hỗ trợ phát triển và bàn giao

US01 yêu cầu; US03 nền tảng; US09 kiểm thử nhập; US25 tích hợp; US26 triển khai/sao lưu; US27 nghiệm thu.

## 5. Ngoài phạm vi MVP đề xuất

AI dự báo; tối ưu tuyến; ERP; robot/IoT; kế toán và thanh toán.

## 6. Điều kiện nghiệm thu phạm vi

Must phải đáp ứng toàn bộ tiêu chí; các luồng chính được kiểm thử, đối soát và kiểm tra quyền. Mỗi US đạt phải truy vết đến minh chứng đúng SHA. US19–20 vẫn là Must, chưa đạt tại bbb37510. Mọi thay đổi phạm vi phải có phê duyệt, ngày và lý do.
