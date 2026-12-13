# PRODUCT BACKLOG

Phiên bản rà soát: `bbb37510be26d657006dc78237d41dad9b014672`. Tiêu chí đề xuất, chờ xác nhận nhóm. Đạt chỉ khi đủ bằng chứng; Một phần có triển khai/minh chứng; Bị chặn chưa thể nghiệm thu; Chờ xác minh thiếu cơ sở.

## Sprint 1

| US | Actor | Nhu cầu | Giá trị | Ưu tiên | Tiêu chí chấp nhận đề xuất | Phụ trách | Trạng thái |
|---|---|---|---|---|---|---|---|
| US01 | Nhóm dự án | Chốt MVP, use case, ERD và quy tắc kho | Thống nhất yêu cầu | Must | Đủ hồ sơ, 27 US, sơ đồ và quy tắc nhất quán, xác nhận chéo | Phương | Một phần |
| US02 | Người dùng, ADMIN | Đăng nhập và phân quyền theo vai trò | Bảo vệ dữ liệu | Must | Đăng nhập đúng/sai, khóa tài khoản, API kiểm tra quyền | Đăng | Một phần |
| US03 | Nhóm dự án | Thiết lập repo, CSDL và bản demo nền | Tái lập môi trường | Must | Có repo, dữ liệu mẫu, hướng dẫn, bản chạy kiểm chứng được | Hồng Anh | Một phần |
| US04 | MANAGER | Quản lý SKU, danh mục và nhà cung cấp | Chuẩn hóa danh mục | Must | Tạo/sửa/tra cứu đúng quyền, không trùng SKU, giữ lịch sử | Đăng | Một phần |
| US05 | MANAGER | Quản lý kho, khu vực và ô lưu trữ | Xác định vị trí | Must | Mã ô duy nhất, bảo quản, khóa ô hợp lệ | Đăng | Một phần |
| US06 | STAFF, MANAGER | Tra cứu tồn theo SKU, lô và vị trí | Biết số dư | Must | Tồn thực, giữ và khả dụng đúng điều kiện lọc | Thành | Một phần |
| US07 | STAFF, MANAGER | Lập phiếu nhập và kiểm tra thực nhận | Ghi hàng đến | Must | Phiếu hợp lệ; ghi số nhận, lô, hạn, tình trạng | Việt Anh | Một phần |
| US08 | MANAGER | Xác nhận nhập kho và ghi nhật ký | Cập nhật tồn | Must | Tăng tồn đúng một lần, ghi IN; từ chối sai quyền/trạng thái | Việt Anh | Một phần |
| US09 | Nhóm dự án | Kiểm thử và demo trọn luồng nhập kho | Kiểm chứng nhập | Must | Lập phiếu đến đối soát, kiểm thử lặp và sai quyền | Việt Anh | Bị chặn |

## Sprint 2

| US | Actor | Nhu cầu | Giá trị | Ưu tiên | Tiêu chí chấp nhận đề xuất | Phụ trách | Trạng thái |
|---|---|---|---|---|---|---|---|
| US10 | CUSTOMER | Khách hàng tạo yêu cầu và theo dõi đơn | Theo dõi nhu cầu | Must | Tạo đơn hợp lệ, chỉ truy cập đơn của mình | Hoàng | Một phần |
| US11 | MANAGER | Duyệt yêu cầu và giữ chỗ tồn khả dụng | Không cấp vượt tồn | Must | Giữ đúng lượng, thiếu tồn bị từ chối, lặp/đồng thời không vượt | Hoàng | Một phần |
| US12 | STAFF, MANAGER | Chặn xuất hàng hết hạn và hư hỏng | Kiểm soát chất lượng | Must | Không phân bổ/xuất lô không đủ điều kiện | Hoàng | Một phần |
| US13 | STAFF, MANAGER | Gợi ý lô theo FEFO và FIFO | Giảm hàng quá hạn | Must | Đúng chính sách, xem gợi ý không đổi tồn | Hoàng | Một phần |
| US14 | MANAGER | Xếp hàng chờ theo hạn giao và dịch vụ | Ưu tiên đơn phù hợp | Should | Thứ tự đúng quy tắc được nhóm chốt | Hoàng | Chờ xác minh |
| US15 | STAFF, MANAGER | Xác nhận lấy hàng và đóng gói | Chuẩn bị đúng hàng | Must | Đúng lô, ô, lượng; không vượt giữ; chỉ đóng gói khi đủ | Hoàng | Một phần |
| US16 | MANAGER, DRIVER | Phân công đơn vị vận chuyển và tài xế | Theo dõi trách nhiệm | Should | Phân công hợp lệ; tài xế chỉ xem chuyến của mình | Hào | Một phần |
| US17 | STAFF, MANAGER | Bàn giao, xác nhận xuất và ghi lịch sử | Ghi giảm tồn | Must | Giảm tồn, giải phóng giữ, ghi OUT một lần | Hào | Một phần |
| US18 | MANAGER, CUSTOMER, DRIVER | Xử lý hủy đơn, nhận trễ và không nhận | Kiểm soát ngoại lệ | Must | Hủy hợp lệ, trả giữ, xử lý ngoại lệ theo chính sách | Hào | Một phần |

## Sprint 3

| US | Actor | Nhu cầu | Giá trị | Ưu tiên | Tiêu chí chấp nhận đề xuất | Phụ trách | Trạng thái |
|---|---|---|---|---|---|---|---|
| US19 | STAFF, MANAGER | Lập phiếu kiểm kê và đối chiếu chênh lệch | Phát hiện lệch tồn | Must | Phiếu theo ô, chốt tồn, đếm, tính lệch, bảo vệ số dư | Mạnh | Bị chặn |
| US20 | MANAGER | Duyệt điều chỉnh và xử lý hàng hư hỏng | Khôi phục số liệu | Must | Đúng quyền, lý do, lịch sử, không dưới lượng giữ, không ghi lặp; xử lý hàng hỏng | Mạnh | Bị chặn |
| US21 | STAFF, MANAGER | Di chuyển lô giữa các vị trí phù hợp | Tổ chức lưu trữ | Should | Đích hợp lệ, đúng lô và lượng, tổng tồn không đổi | Thành | Một phần |
| US22 | STAFF, MANAGER | Cảnh báo tồn thấp và lô gần hết hạn | Chủ động kiểm soát | Must | Đúng ngưỡng, hạn và dữ liệu | Thành | Một phần |
| US23 | MANAGER | Dashboard và xuất báo cáo nhập–xuất–tồn | Hỗ trợ quyết định | Must | Báo cáo đúng kỳ, khớp số dư và dữ liệu xuất | Thành | Một phần |
| US24 | MANAGER | Tra cứu lịch sử lô và nhật ký thao tác | Truy vết | Must | Lô, chứng từ, lượng, loại biến động, thời điểm, người thao tác | Thành | Một phần |
| US25 | Nhóm dự án | Kiểm thử tích hợp, phân quyền và đồng thời | Đảm bảo đúng đắn | Must | Thực thi ca thống nhất, kết quả, SHA, minh chứng | Việt Anh | Bị chặn |
| US26 | Nhóm dự án | Triển khai demo và hướng dẫn sao lưu | Tái lập bàn giao | Must | Bản chạy, hướng dẫn, sao lưu/khôi phục và demo được xác minh | Hồng Anh | Một phần |
| US27 | Nhóm dự án | Nghiệm thu MVP, hoàn thiện báo cáo và demo | Bàn giao | Must | Hồ sơ, demo đúng SHA, truy vết, biên bản xác nhận | Phương | Bị chặn |

## Quản lý phạm vi

27 US duy nhất, 24 Must và 3 Should (US14, US16, US21). Sprint 1: 9 Must; Sprint 2: 7 Must, 2 Should; Sprint 3: 8 Must, 1 Should. US19–20 giữ Must. Không thay đổi phạm vi nếu chưa phê duyệt. Thành phối hợp SQL/UI US19–20. Nhiệm vụ kỹ thuật nằm trong Sprint Backlog.
