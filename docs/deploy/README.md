# Bàn giao triển khai kho trung chuyển

**Nguyễn Hồng Anh, Nhóm 19**

Ngày đối chiếu 13/12/2026. Bản ứng dụng [`79b6300`](https://github.com/ManhCR7J97Vrus/CNPMproject/tree/79b6300cd0f8acbf2d8a326b35639847e0b4a669) của `ManhCR7J97Vrus/CNPMproject`. Nhánh bàn giao `feat/demo-release`.

**139/139 ca đạt** với bộ kiểm thử tại [`0504662`](https://github.com/ManhCR7J97Vrus/CNPMproject/commit/05046628124f1889639c362faa348b6b272abb06). Hai lượt liên tiếp trên cùng schema MySQL tạm đều đạt 127 ca đơn vị và 12 ca tích hợp, không bỏ qua ca nào.

**Đã chạy thành công JAR và khôi phục dữ liệu trên MySQL tạm.** Sau phục hồi, cả 13 bảng với 175 dòng đều khớp nguồn. Ứng dụng đọc lại được tồn kho và báo cáo. [Biên bản kiểm tra](verification.md) ghi kết quả mới và lịch sử các lượt thử ở mục 3.

| Việc cần làm | Tài liệu sử dụng |
|---|---|
| Chạy đúng phiên bản, chọn cổng, cấp tài khoản, xử lý lỗi | [Hướng dẫn triển khai](deployment-guide.md) |
| Sao lưu MySQL, phục hồi thử vào đích độc lập và kiểm tra số dư | [Sao lưu và khôi phục](backup-restore.md) |
| Đối chiếu SHA, môi trường, phép kiểm và kết quả còn thiếu | [Biên bản kiểm tra](verification.md) |
| Tra mã KT, TC và kiểm tra từng bước hủy đơn đã đóng gói | [Bộ kiểm thử MySQL · 12 ca](../test/mysql-workflows/retest-79b6300.md) |

## Trạng thái bàn giao

| Hạng mục | Kết quả và việc tiếp theo |
|---|---|
| Mã chạy | Git đã có `compose.yaml` ở gốc và một tệp khởi tạo `backupdata.sql`. Dùng đúng SHA trong biên bản. |
| Kiểm kê | Bản này có 13 bảng. `stocktakes`, `stocktake_lines` và UI kiểm kê đang chờ tích hợp. [Thiết kế của Nguyễn Xuân Thành](../database/README.md) chỉ dùng để đối chiếu. |
| Môi trường sạch | Đã chạy từ bản xuất Git sạch trên Windows bằng JDK 17 và MySQL 8.4.11. Compose đọc được cấu hình. Cần kiểm tra tiếp Docker Engine, image, mount và volume mới. |
| Kiểm thử MySQL | [12/12 ca tích hợp đạt](../test/mysql-workflows/retest-79b6300.md). KT-23 xác minh giao dịch hoàn tác khi hủy đơn đã đóng gói. Chưa xác nhận thông báo từ chối và quy trình trả hàng. |
| Dữ liệu | Đã sao lưu, kiểm tra SHA-256, nạp vào máy chủ MySQL tạm thứ hai và so sánh dữ liệu. Chỉ dùng dữ liệu thử. |
| Demo bên ngoài | **Chưa có URL được xác minh.** Chỉ ghi nhận sau khi người chấm mở được từ thiết bị của họ, đăng nhập và thử đúng quyền. |
| Tài khoản | Đã đăng nhập qua API bằng sáu tài khoản thuộc năm vai trò trên môi trường tạm. Chưa cấp tài khoản cho người chấm. Không gửi mật khẩu qua Git. |

`http://localhost:8090/` chỉ dùng trên máy chạy ứng dụng với cấu hình mặc định. Nếu gửi địa chỉ này cho người chấm, trình duyệt sẽ kết nối đến máy của chính họ.

## Component Diagram

![Trình duyệt gọi API qua Spring Security, Controller, Service và Repository để truy cập MySQL](component-diagram.svg)

Ví dụ đọc tồn kho theo [InventoryController](../../warehouse/src/main/java/com/warehouse/controller/InventoryController.java) và [InventoryServiceImpl](../../warehouse/src/main/java/com/warehouse/service/impl/InventoryServiceImpl.java). Trình duyệt gửi `GET /api/v1/inventory` kèm JWT. Chỉ `STAFF` hoặc `MANAGER` được đọc. Dịch vụ dùng `InventoryRepository` để lấy số dư và `StockLedger` để xét điều kiện cấp hàng. Dữ liệu trả về trình duyệt dưới dạng JSON.

## Deployment Diagram

![Một máy chạy Docker với ứng dụng Spring Boot, MySQL 8.4 và volume dữ liệu riêng](deployment-diagram.svg)

Sơ đồ thể hiện cấu hình mặc định của [Compose](../../compose.yaml) và [Dockerfile](../../warehouse/Dockerfile). Các đường kết nối mô tả thiết kế. Hai hình không phải bằng chứng ứng dụng đã chạy. Chưa có căn cứ đưa CI hoặc máy chủ demo vào sơ đồ.

## Khi chuyển cho nhóm kiểm tra

1. Đối chiếu SHA ứng dụng, tên dự án Compose, cổng và volume với [biên bản](verification.md). Nếu mã đổi, ghi lượt kiểm tra mới theo SHA mới.
2. Sau khi được phép, chạy các ca cơ bản và [bộ hồi quy giao diện](../test/ui/regression.md). Ghi lỗi theo [mẫu chuyển lỗi](../test/ui/bug-handoff.md).
3. Đính kèm bằng chứng đã che thông tin nhạy cảm. Giữ dump, tệp cấu hình cá nhân và thông tin đăng nhập ngoài kho Git.
4. Chỉ xác nhận từng hạng mục có kết quả thực tế. Ghi riêng những phần phụ thuộc vào thay đổi schema hoặc quyền truy cập demo.
