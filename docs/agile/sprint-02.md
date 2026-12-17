# SPRINT 2 – ĐƠN HÀNG, XUẤT KHO VÀ GIAO NHẬN

## 1. Sprint Goal

Đơn hàng, xuất kho và giao nhận.

## 2. Sprint Backlog

| US | Ưu tiên | Phụ trách | Nhiệm vụ hỗ trợ | Nội dung |
|---|---|---|---|---|
| US10 | Must | Hoàng | S2-T01 | Khách hàng tạo yêu cầu và theo dõi đơn |
| US11 | Must | Hoàng | S2-T02 | Duyệt yêu cầu và giữ chỗ tồn khả dụng |
| US12 | Must | Hoàng | S2-T03 | Chặn xuất hàng hết hạn và hư hỏng |
| US13 | Must | Hoàng | S2-T04 | Gợi ý lô theo FEFO và FIFO |
| US14 | Should | Hoàng | S2-T05 | Xếp hàng chờ theo hạn giao và dịch vụ |
| US15 | Must | Hoàng | S2-T06 | Xác nhận lấy hàng và đóng gói |
| US16 | Should | Hào | S2-T07 | Phân công đơn vị vận chuyển và tài xế |
| US17 | Must | Hào | S2-T08 | Bàn giao, xác nhận xuất và ghi lịch sử |
| US18 | Must | Hào | S2-T09 | Xử lý hủy đơn, nhận trễ và không nhận |

## 3. Sản phẩm bàn giao kỳ vọng

Quy trình xuất, phân bổ, giữ chỗ, giao nhận; Sequence, Activity, Observer và kết quả kiểm thử.

## 4. Kịch bản review

Tạo đơn → duyệt → phân bổ → lấy → đóng gói → bàn giao; thử thiếu tồn, duyệt đồng thời, hủy và bàn giao lặp.

## 5. Kết quả rà soát tại bbb37510

Có API đơn, giữ chỗ, gợi ý, lấy, đóng gói, bàn giao, hủy và chuyến. Cần xác minh US14, ngoại lệ giao nhận và tích hợp.

| Trạng thái | Số lượng |
|---|---:|
| Theo kế hoạch | 9 |
| Đạt đầy đủ | 0 |
| Một phần | 8 |
| Bị chặn | 0 |
| Chờ xác minh | 1 |

Kết quả là rà soát hồ sơ, không phải review lịch sử. Tỷ lệ nghiệm thu thực tế chưa xác định. Minh chứng bổ sung sau mốc rà soát được phân biệt trong [ma trận truy vết](../traceability.md). 
