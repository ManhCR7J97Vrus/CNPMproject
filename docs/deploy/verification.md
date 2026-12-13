# Biên bản kiểm tra triển khai

**Nguyễn Hồng Anh — 13/12/2026, giờ Việt Nam**

[Hồ sơ bàn giao](README.md) · [Các bước chạy](deployment-guide.md) · [Quy trình phục hồi](backup-restore.md)

**Kết luận.** Đã kiểm tra cấu hình và mã tại một SHA cố định. Compose CLI đọc được cấu hình mặc định và bộ biến thử. Chưa có kết quả chạy ứng dụng trên máy sạch hoặc xác nhận người chấm truy cập được từ bên ngoài.

## 1. Mốc đối chiếu

| Thành phần | Thông tin thực tế |
|---|---|
| Repo và bản kiểm tra | [ManhCR7J97Vrus/CNPMproject](https://github.com/ManhCR7J97Vrus/CNPMproject/commit/79b6300cd0f8acbf2d8a326b35639847e0b4a669), `origin/main` tại `79b6300cd0f8acbf2d8a326b35639847e0b4a669` |
| Nhánh bàn giao | `feat/demo-release` tách từ SHA trên. Commit tài liệu có SHA riêng, không phải một bản build mới. |
| Bản trên máy | `main` tại `a167aa02dbbb57ea66c435fc2ccc8ded37d57ddf` có thay đổi chưa commit. Chỉ sử dụng Git blob từ bản kiểm tra cho phần đối chiếu. |
| Máy thực hiện | Windows x64, phiên bản hệ điều hành `10.0.26300`, PowerShell 7.7.0, Git 2.56.0.windows.2 |
| Công cụ | Docker Compose CLI độc lập v2.39.4. Không tìm thấy `docker`, `java`, `mvn`, `mysql`, `mysqldump` trên PATH của phiên. Chưa kiểm tra kết nối Docker Engine. |
| Phạm vi | Phân tích tĩnh qua `git show` và `git ls-tree`. Không clone để chạy thử, không build, không tạo container hay volume, không kết nối database. |

### Dấu kiểm tra tệp nguồn

SHA-256 tính trên byte của `git show <SHA>:<đường-dẫn>`. Bản checkout Windows chuyển LF sang CRLF có thể có mã băm khác.

| Tệp trong Git | SHA-256 |
|---|---|
| [compose.yaml](../../compose.yaml) | `eebe02b6d582038d1f35d40319964f50e443f5cd3b72459adabb76c2e8d56646` |
| [Dockerfile](../../warehouse/Dockerfile) | `b1fbe8a9143c5e8762f25b5112f3b8d5cb89932380789b5844218c34f34eaecc` |
| [backupdata.sql](../../backupdata.sql) | `bef7d97abdd345ed041ecaf015a85c08de8ccd09ce08cae400c5c5f7fc768cb3` |

## 2. Phép kiểm đã thực hiện

Đầu vào của Compose là nội dung `compose.yaml` lấy từ Git qua stdin, trong thư mục tài liệu không có `.env`. Đã đọc kết quả `config --format json` trong bộ nhớ và chỉ ghi các trường cần thiết. Các lệnh sau minh họa cách lặp lại bằng CLI độc lập từ repo ở đúng bản. Thay `docker-compose` bằng `docker compose` nếu dùng plugin.

```sh
git show 79b6300cd0f8acbf2d8a326b35639847e0b4a669:compose.yaml | docker-compose -f - config --quiet
git show 79b6300cd0f8acbf2d8a326b35639847e0b4a669:compose.yaml | docker-compose -f - config --services
git show 79b6300cd0f8acbf2d8a326b35639847e0b4a669:compose.yaml | docker-compose -f - config --volumes
git show 79b6300cd0f8acbf2d8a326b35639847e0b4a669:compose.yaml | docker-compose -f - config --images
```

| Mã | Phép kiểm | Kết quả quan sát |
|---|---|---|
| CFG01 | Đọc cấu hình | Cả bốn phép kiểm trả mã 0. Dịch vụ `mysql`, `app`. Volume logic `mysql_data`. Image `mysql:8.4` và tên build mặc định `cnpmproject-app`. Chưa tải hoặc tạo image. |
| CFG02 | Phân giải mặc định | `127.0.0.1:8090 → app:8090/tcp`. `mysql:3306` không có cổng công bố. Mạng `cnpmproject_default` và volume `cnpmproject_mysql_data`. |
| CFG03 | Kiểm tra biến trong bộ nhớ | Đặt `APP_PORT=18090`, `WAREHOUSE_DB_NAME=qa_db`, `WAREHOUSE_DB_USER=qa_user`, `WAREHOUSE_DEMO=false`, `JWT_EXPIRATION_SECONDS=900`. Cổng máy chủ đổi thành 18090, ứng dụng vẫn ở 8090. Tên DB, người dùng và mật khẩu khớp giữa hai dịch vụ. Cờ demo và thời hạn lần lượt là false và 900. |
| CFG04 | Thử truyền `JWT_SECRET` giả từ môi trường tiến trình Compose | Kết quả phân giải không có `JWT_SECRET` trong `app.environment` ở cả hai lượt. [Cấu hình dev](../../warehouse/src/main/resources/application-dev.yml) có khóa ngẫu nhiên dự phòng. Không bảo đảm đăng nhập còn hiệu lực sau restart. |
| CFG05 | Kiểm tra quan hệ khởi động và tệp | `app` chờ `mysql` healthy. Có một mount dữ liệu và một mount SQL chỉ đọc. Dùng Git xác nhận tệp SQL, Dockerfile, POM và `src` có trong bản kiểm tra. Chưa thử quyền mount hoặc đọc tệp trong container. |
| DB01 | Đọc câu lệnh định nghĩa trong Git | 13 bảng InnoDB, 27 khóa ngoại, một view `v_inventory_available`. Có `supplier_products` và `shipments.driver_user_id`. Không có `stocktakes` hoặc `stocktake_lines`. |
| DB02 | Đếm các bộ giá trị INSERT của bản mẫu bằng phân tích văn bản | `inventory` có 11 dòng, tổng tồn thực 2.894, tổng giữ 270, không thấy dòng giữ vượt tồn. `inventory_movements` có 20 dòng. Đây không phải kết quả truy vấn MySQL. |
| APP01 | Đọc mã và tài nguyên | [AuthController](../../warehouse/src/main/java/com/warehouse/controller/AuthController.java) trả hằng `UP`. [SecurityConfig](../../warehouse/src/main/java/com/warehouse/config/SecurityConfig.java) cho phép health và login. [AccountBootstrap](../../warehouse/src/main/java/com/warehouse/service/impl/AccountBootstrap.java) chỉ tạo tài khoản thiếu. Không xác nhận API thực tế bằng phép đọc này. |

Không sử dụng kết quả Maven từ thư mục cục bộ, kết quả thử phiên bản khác hoặc hình minh họa làm bằng chứng cho SHA đã chọn. [Biên bản của Nguyễn Xuân Thành](../database/verification.md) mô tả môi trường riêng dựa trên `8662d2c` và thay đổi cục bộ. Commit [43a1bc4](https://github.com/ManhCR7J97Vrus/CNPMproject/commit/43a1bc436ca6189e23be65b68a8f33046bc5d8d0) bổ sung tài liệu. Việc tích hợp schema, UI và API kiểm kê cần được kiểm tra lại trên SHA mới.

## 3. Danh sách chờ kiểm tra thực tế

Mỗi ca phải ghi ngày giờ, SHA, môi trường, người kiểm tra, kết quả quan sát và vị trí bằng chứng. Không dùng kết quả mong đợi để điền cột thực tế.

| Mã | Thao tác được đề xuất sau khi có phép | Điều kiện đạt | Thực tế |
|---|---|---|---|
| RUN01 | Clone đúng SHA trên máy sạch. Ghi phiên bản Docker client, Engine, Compose, kiến trúc, cổng và project mới. | Working tree sạch, chưa có volume trùng, Docker Server sẵn sàng. | Chưa kiểm chứng |
| RUN02 | Build và khởi động hai dịch vụ. Kiểm tra `ps -a` và log đã lọc. | Build thành công, mysql healthy, app khởi động, mount đúng. | Chưa kiểm chứng |
| RUN03 | Mở trang gốc và health. Gọi inventory không có token. | Có giao diện đăng nhập, health 200 và `UP`, inventory 401. | Chưa kiểm chứng |
| RUN04 | Đăng nhập theo vai trò rồi đọc tồn và báo cáo. | MANAGER đọc tồn, STAFF không đọc được báo cáo quản lý, tài khoản bị khóa không đăng nhập được. | Chưa kiểm chứng |
| RUN05 | So số dư từ API với SQL chỉ đọc trên volume mới. Dừng rồi chạy lại cùng project, không xóa volume. | Số dư, mã lô, ô và số tài khoản giữ nguyên khi không có giao dịch. Đăng nhập lại nếu token hết hiệu lực. | Chưa kiểm chứng |
| BK01 | Sao lưu nguồn đã được phép và ghi SHA-256. | Lệnh thành công, kích thước hợp lệ, hash khớp sau chuyển. | Chưa kiểm chứng |
| BK02 | Phục hồi thử vào đích trống biệt lập, đối chiếu theo [quy trình](backup-restore.md). | Không lỗi, nguồn nguyên vẹn, schema, số lượng, số dư và view khớp nguồn. | Chưa kiểm chứng |
| DEMO01 | Người chấm mở URL từ thiết bị của mình, đăng nhập bằng tài khoản riêng và tra dữ liệu mẫu. | Có xác nhận từ người chấm kèm thời điểm, URL, SHA, vai trò và thời hạn truy cập. | Chưa có URL đã xác minh |

## 4. Phiếu xác nhận cho lần chạy sau

| Nội dung cần ghi | Tình trạng |
|---|---|
| Người chạy, người đối chiếu, thời gian, SHA triển khai | Chờ xác nhận |
| OS, Docker Engine, Compose, image ID hoặc digest, project, cổng, volume | Chưa có thông tin của máy thử |
| Kết quả từng mã RUN, đường dẫn log hoặc ảnh đã che dữ liệu | Chờ chạy |
| Mã bản sao, hash, thời gian phục hồi, sai lệch nguồn và đích | Chờ diễn tập |
| URL ngoài máy chạy, người chấm xác nhận, vai trò, hạn thu hồi | Chưa xác nhận. `localhost` không phải URL bàn giao. |
| Kết luận nghiệm thu và việc cần xử lý | Chưa đủ minh chứng vận hành |

Không chụp token, mật khẩu, cookie, toàn bộ kết quả `config` hoặc dữ liệu khách. Ghi mã lỗi, bước tái hiện, môi trường và khác biệt so với mong đợi vào [phiếu chuyển lỗi](../test/ui/bug-handoff.md).
