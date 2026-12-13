# Biên bản kiểm tra triển khai

**Nguyễn Hồng Anh — 13/12/2026, giờ Việt Nam**

[Hồ sơ bàn giao](README.md) · [Các bước chạy](deployment-guide.md) · [Quy trình phục hồi](backup-restore.md)

**Chạy JAR, sao lưu và phục hồi thử đều đạt** trên Windows với MySQL 8.4.11. Có một lỗi ở bước đăng nhập của bộ kiểm thử tích hợp. Chưa xác nhận chạy container, thao tác giao diện hay truy cập demo bên ngoài.

## 1. Mốc đối chiếu

| Thành phần | Thông tin thực tế |
|---|---|
| Repo và bản kiểm tra | [ManhCR7J97Vrus/CNPMproject](https://github.com/ManhCR7J97Vrus/CNPMproject/commit/79b6300cd0f8acbf2d8a326b35639847e0b4a669), `origin/main` tại `79b6300cd0f8acbf2d8a326b35639847e0b4a669` |
| Nhánh bàn giao | `feat/demo-release` tách từ SHA trên. Commit tài liệu có SHA riêng, không phải một bản build mới. |
| Bản trên máy | `main` tại `a167aa02dbbb57ea66c435fc2ccc8ded37d57ddf` có thay đổi chưa commit. Chỉ sử dụng Git blob từ bản kiểm tra cho phần đối chiếu. |
| Máy thực hiện | Windows x64, phiên bản hệ điều hành `10.0.26300`, PowerShell 7.7.0, Git 2.56.0.windows.2 |
| Công cụ | Docker Compose CLI độc lập v2.39.4, Amazon Corretto 17.0.21, Maven 3.9.11, MySQL Community Server và công cụ dòng lệnh 8.4.11. Dùng đường dẫn riêng cho bộ công cụ. |
| Phạm vi | Đối chiếu Git và Compose ở mục 2. Build từ bản xuất Git và chạy trực tiếp ở mục 3–4. Không có Docker Engine khả dụng trong phiên này. |

### Dấu kiểm tra tệp nguồn

SHA-256 tính trên byte của `git show <SHA>:<đường-dẫn>`. Bản checkout Windows chuyển LF sang CRLF có thể có mã băm khác.

| Tệp trong Git | SHA-256 |
|---|---|
| [compose.yaml](../../compose.yaml) | `eebe02b6d582038d1f35d40319964f50e443f5cd3b72459adabb76c2e8d56646` |
| [Dockerfile](../../warehouse/Dockerfile) | `b1fbe8a9143c5e8762f25b5112f3b8d5cb89932380789b5844218c34f34eaecc` |
| [backupdata.sql](../../backupdata.sql) | `bef7d97abdd345ed041ecaf015a85c08de8ccd09ce08cae400c5c5f7fc768cb3` |

## 2. Kiểm tra tĩnh cấu hình và mã nguồn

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

## 3. Chạy ứng dụng từ bản xuất sạch

Ngày 13/12/2026, giờ Việt Nam. Dùng `git archive` tại SHA ở mục 1, không mang theo `.env`, thư mục build hay thay đổi cục bộ. Đối chiếu 237 tệp với Git trước khi build, không có sai khác nội dung sau khi chuẩn hóa xuống dòng. Đây là thư mục và cơ sở dữ liệu mới trên máy có sẵn công cụ, chưa thử cài từ đầu trên máy trắng.

| Mã | Phép kiểm | Kết quả |
|---|---|---|
| RUN01 | Chạy Compose với `-p cnpm-ha-01 config --quiet` và `config --services` từ bản xuất | Thành công, có `mysql` và `app`. Chỉ đọc cấu hình. |
| RUN02 | Chạy `mvn -B -ntp -o package` trong `warehouse` với kho phụ thuộc cục bộ đã chuẩn bị | `BUILD SUCCESS` lúc 08:12:59, thời gian 25,984 giây. Tổng 139 ca, 127 đạt, 12 bỏ qua, 0 lỗi. |
| RUN03 | Chạy `java -jar` với profile `dev`, `WAREHOUSE_DEMO=true`, tên quản trị `demo_admin`, JWT 3.600 giây, không đặt `JWT_SECRET` | Ứng dụng báo sẵn sàng lúc 08:17:07 sau 7,984 giây. `GET /` và `GET /js/pages/index.js` trả 200, có biểu mẫu đăng nhập và mã gọi login. Health trả 200 với `UP`. |
| RUN04 | Đăng nhập, kiểm tra quyền và đối chiếu truy vấn | Sáu tài khoản đăng nhập được. Sai mật khẩu hoặc đọc tồn không có token đều trả 401. Chi tiết bên dưới. |
| RUN05 | Dừng ứng dụng và MySQL, mở lại trên cùng thư mục dữ liệu nguồn | Dữ liệu 13 bảng giữ nguyên. JWT cũ nhận 401. Đăng nhập lại thành công, số dư khớp SQL. |

SHA-256 của `warehouse-0.0.1-SNAPSHOT.jar` là `febc0140918177907ad194e0866bab5bb795c488e2eb5343040e7710c4435712`.

### Đăng nhập và phân quyền qua HTTP

Các đường dẫn API dưới đây có tiền tố `/api/v1`. Ứng dụng thử chỉ lắng nghe trên `127.0.0.1:50072`. Đây là cổng tạm, không phải địa chỉ demo.

| Tài khoản | Vai trò | Kết quả thực tế |
|---|---|---|
| `demo_admin` | ADMIN | Đọc danh sách, tạo và khóa một tài khoản thử qua `/users` đều trả 200. |
| `manager` | MANAGER | `/inventory/summary` và `/reports/stock-summary` trả 200. `/users` trả 403. |
| `staff` | STAFF | `/inventory` trả 200. Cùng báo cáo tồn kho trả 403. |
| `customer`, `customer2` | CUSTOMER | Cả hai đọc được `/outbound-orders`, HTTP 200. |
| `driver` | DRIVER | `/shipments/mine` trả 200. |

Tài khoản STAFF mới `qa_backup_ha` đăng nhập được trước khi khóa. Sau khi khóa, cả đăng nhập lại và đọc tồn bằng token vừa cấp đều trả 401. Dùng trạng thái khóa của tài khoản này để phân biệt bản sao với dữ liệu mẫu ban đầu.

### Lỗi khi bật 12 ca tích hợp

Lúc 08:17:50–08:18:07, chạy riêng `mvn -B -ntp -o -Dtest=WarehouseWorkflowTest test` với `WAREHOUSE_MYSQL_TEST=true` trên một MySQL tạm khác, cổng 49671. Nạp cùng dữ liệu mẫu và đặt tên quản trị `admin` cùng mật khẩu thử mới.

**Không đạt ở bước chuẩn bị.** [WarehouseWorkflowTest.java](../../warehouse/src/test/java/com/warehouse/controller/WarehouseWorkflowTest.java) dòng 59 gọi đăng nhập `admin` trong `@BeforeAll`, mong đợi 200 nhưng nhận 401. Maven báo `BUILD FAILURE`. Chưa chạy được nội dung 12 ca, không cộng các ca này vào số đạt.

Truy vấn trước và sau khi chạy đều thấy `admin` có sẵn, thiếu `supplier` và `dispatcher` mà bộ test cũng yêu cầu. [AccountBootstrap](../../warehouse/src/main/java/com/warehouse/service/impl/AccountBootstrap.java) bỏ qua tên đã tồn tại. Cần đối chiếu dữ liệu khởi tạo dành riêng cho bộ test trước khi chạy lại. Không thay đổi tài khoản có sẵn để làm cho test đạt.

## 4. Sao lưu và khôi phục trên hai máy chủ MySQL tạm

Lượt `test-8b707095` từ 08:16:53 đến 08:17:38 ngày 13/12/2026. Cả hai tiến trình chỉ nghe trên `127.0.0.1`, dùng `--no-defaults`, cổng và thư mục dữ liệu riêng. Kiểm tra PID, `@@datadir`, `@@port` và UUID máy chủ. Hai schema đều có 0 đối tượng trước khi nạp. Không kết nối tới database đang dùng.

1. **Nguồn** dùng `warehouse_db` tại cổng 50070. Nạp `backupdata.sql` từ bản xuất sạch được 168 dòng, gồm 14 tài khoản. Ứng dụng tạo thêm sáu tài khoản và phép thử tạo thêm một tài khoản.
2. **BK01 đạt.** Dừng ứng dụng để không phát sinh ghi. Dùng tài khoản MySQL `warehouse` và các tùy chọn `mysqldump` trong [hướng dẫn sao lưu](backup-restore.md). Lệnh trả mã 0 sau khoảng 0,12 giây. Tệp dài 39.684 byte, không có lệnh chọn hoặc tạo database. Dừng MySQL nguồn trước khi phục hồi.
3. **BK02 đạt.** Sao chép tệp, so SHA-256 rồi nạp qua đầu vào chuẩn của `mysql` vào `warehouse_restore` trên cổng 50071. Lệnh trả mã 0 sau khoảng 0,44 giây, chỉ tính thời gian nhập. Truy vấn lại bằng tài khoản ứng dụng.
4. **BK03 đạt.** Khởi động cùng JAR trên đích. Health và đăng nhập MANAGER trả 200. API tồn kho khớp SQL theo từng lô và ô. Toàn bộ JSON báo cáo từ 01/09 đến 30/11/2026 khớp nguồn, gồm 9 dòng với tổng tồn cuối kỳ 2.894. Tài khoản thử vẫn bị khóa và đăng nhập trả 401.

| Đối soát | Nguồn ngay trước sao lưu | Đích sau khi nạp |
|---|---:|---:|
| Bảng / khóa ngoại | 13 / 27 | 13 / 27 |
| Dòng dữ liệu / tài khoản | 175 / 21 | 175 / 21 |
| Dòng trong `v_inventory_available` | 11 | 11 |
| Cặp lô và ô / dòng có tồn hoặc giữ âm hay giữ vượt tồn | 11 / 0 | 11 / 0 |
| Tồn thực / đang giữ | 2.894 / 270 | 2.894 / 270 |
| Số biến động / `MAX(movement_id)` | 20 / 20 | 20 / 20 |
| Tài khoản `qa_backup_ha` có `is_active=0` | 1 | 1 |

**SHA-256 của bản sao trước và sau khi chuyển** là `ecb8ff0a4a64a440f61a00a035c62331de493923099a428244bbeacf277ea3a6`.

**Đối chiếu toàn bộ dữ liệu.** Đọc từng bảng bằng `mysql -B -N` với `utf8mb4`, sắp xếp các dòng của `SELECT *`, ghép bằng LF rồi tính SHA-256. So sánh số dòng và mã băm riêng của từng bảng. Cả 13 bảng khớp trước và sau khi chạy JAR trên đích. Mã băm tổng hợp của ánh xạ tên bảng sang mã băm, dùng `json.dumps(rows, sort_keys=True)` và UTF-8, là `24907a0791c5bbc5b2042aaacbeb338b35f6af3ee87df6cc49cc22b069c13c4b`. Các mã này chỉ áp dụng cho lần thử trên.

Đã dừng các tiến trình thử và xóa hai tệp dump tạm sau đối chiếu. Không đưa dữ liệu, mật khẩu, JWT hoặc log thô lên Git.

## 5. Phần còn chờ xác minh

| Hạng mục | Cần bổ sung |
|---|---|
| Docker trên máy sạch | Phiên bản Engine, image ID, build, trạng thái healthy, mount và dữ liệu sau khi khởi động lại cùng volume. Chạy lại quy trình sao lưu bằng container. |
| Kiểm thử | Xử lý điều kiện đăng nhập của 12 ca tích hợp. Thử giao diện trong trình duyệt theo [bộ hồi quy](../test/ui/regression.md). |
| Demo bên ngoài | Chưa có URL hoặc xác nhận từ người chấm. Chỉ ghi đạt sau khi người chấm mở được URL, đăng nhập bằng tài khoản riêng và kiểm tra đúng quyền. Ghi SHA, thời điểm và hạn thu hồi. |

Khi chuyển lỗi, ghi các bước tái hiện và kết quả đã che thông tin nhạy cảm vào [phiếu chuyển lỗi](../test/ui/bug-handoff.md).
