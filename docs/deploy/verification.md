# Biên bản kiểm tra triển khai

**Nguyễn Hồng Anh — 13/12/2026, giờ Việt Nam**

[Hồ sơ bàn giao](README.md) · [Các bước chạy](deployment-guide.md) · [Quy trình phục hồi](backup-restore.md)

**139/139 ca đạt ở [`0504662`](https://github.com/ManhCR7J97Vrus/CNPMproject/commit/05046628124f1889639c362faa348b6b272abb06)** trên Windows với MySQL 8.4.11. Cả hai lượt liên tiếp đều chạy đủ 127 ca đơn vị và 12 ca tích hợp. JAR, sao lưu và khôi phục thử đã được kiểm tra trên bản ứng dụng `79b6300`. Chưa xác nhận chạy container, thao tác giao diện hay truy cập demo bên ngoài.

## 1. Mốc đối chiếu

| Thành phần | Thông tin thực tế |
|---|---|
| Repo và bản kiểm tra | [ManhCR7J97Vrus/CNPMproject](https://github.com/ManhCR7J97Vrus/CNPMproject/commit/79b6300cd0f8acbf2d8a326b35639847e0b4a669), mốc `origin/main` khi tách nhánh là `79b6300cd0f8acbf2d8a326b35639847e0b4a669` |
| Nhánh bàn giao | `feat/demo-release`. So với `79b6300`, thay đổi duy nhất trong `warehouse/` ở `05046628124f1889639c362faa348b6b272abb06` là `WarehouseWorkflowTest.java`. |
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

### Kết quả hiện tại · 0504662

Đã đối chiếu SHA-256 của [file test](../../warehouse/src/test/java/com/warehouse/controller/WarehouseWorkflowTest.java) trong Git với file dùng để chạy Maven. Cả hai đều là `f7338347d2928f6c2e94bb95e5819956ab064d1dba6f977305126c1e52e13648`. Bật `WAREHOUSE_MYSQL_TEST=true` và chạy `mvn -B -ntp -o test` với kho phụ thuộc đã chuẩn bị. Xem [điều kiện chạy](deployment-guide.md) và [bảng đối chiếu 12 ca với mã KT và TC](../test/mysql-workflows/retest-79b6300.md).

| Giờ Việt Nam ngày 13/12/2026 | Cổng MySQL tạm | Kết quả |
|---|---:|---|
| 21:43:46–21:44:18 | 54716 | Dữ liệu mẫu có sẵn `admin`. 12/12 ca tích hợp đạt. Tên đăng nhập, mật khẩu đã băm và trạng thái của 14 tài khoản ban đầu giữ nguyên. |
| 21:44:50–21:45:15 | 54758 | Schema có bảng và view, ban đầu không có dữ liệu. 139/139 ca đạt. |
| 21:45:15–21:45:40 | 54758 | Chạy lại trên cùng schema, giữ dữ liệu của lượt trước. 139/139 ca đạt. |

Hai lượt trên cổng 54758 đều báo `Tests run: 139, Failures: 0, Errors: 0, Skipped: 0` và `BUILD SUCCESS`. Trước lượt đầu, phép thử với tên schema ngoài danh sách cho phép đã bị chặn trước khi tạo tài khoản. Đã dừng MySQL tạm và dọn thư mục thử.

**KT-23 kiểm tra hoàn tác.** Khi hủy trực tiếp đơn đã đóng gói, test yêu cầu nguyên nhân gốc là `SQLException` có tên ràng buộc `ck_outitem_qty` và so sánh lại đơn, tồn, lịch sử biến động. Cả đơn 22 và 31 vẫn ở `PACKED`, tồn thực 10, đã lấy 8 và giữ 8. Hành vi ứng dụng chưa thay đổi. Thông báo từ chối cho người dùng và hai bước trả hàng, duyệt hủy lại chưa được kiểm chứng.

### Lịch sử · Bộ kiểm thử gốc tại 79b6300

Lúc 08:17:50–08:18:07, chạy riêng `mvn -B -ntp -o -Dtest=WarehouseWorkflowTest test` với `WAREHOUSE_MYSQL_TEST=true` trên một MySQL tạm khác, cổng 49671. Nạp cùng dữ liệu mẫu và đặt tên quản trị `admin` cùng mật khẩu thử mới.

**BUG-03. Đăng nhập thất bại ở bước chuẩn bị.** [WarehouseWorkflowTest.java tại 79b6300](https://github.com/ManhCR7J97Vrus/CNPMproject/blob/79b6300cd0f8acbf2d8a326b35639847e0b4a669/warehouse/src/test/java/com/warehouse/controller/WarehouseWorkflowTest.java) dòng 59 gọi đăng nhập `admin` trong `@BeforeAll`, mong đợi 200 nhưng nhận 401. Maven báo `BUILD FAILURE`. Chưa chạy được nội dung 12 ca, không cộng các ca này vào số đạt.

Truy vấn trước và sau khi chạy đều thấy `admin` có sẵn, thiếu `supplier` và `dispatcher` mà bộ test cũng yêu cầu. [AccountBootstrap](../../warehouse/src/main/java/com/warehouse/service/impl/AccountBootstrap.java) bỏ qua tên đã tồn tại. Ở lượt tiếp theo, dùng dữ liệu riêng trên MySQL tạm. Cả tám tên đăng nhập đều trả 200. Hai tên `supplier` và `dispatcher` chỉ được gán vai trò `CUSTOMER` để thử đăng nhập. Bộ gốc tiếp tục dừng ở dòng 67 vì tìm `code=NCC-DEMO`, trong khi API trả `code=SUP-11` và `licenseNo=NCC-DEMO`. Cả hai lượt đều chưa chạy thân của 12 ca.

### Lịch sử · Các bản thử trước 0504662

**Hai lượt cuối của bản tạm có 11 ca đạt và 1 ngoại lệ.** Chỉ điều chỉnh `WarehouseWorkflowTest.java` trên bản xuất riêng của `79b6300`. Mỗi lượt dùng một MySQL 8.4.11 mới, chỉ lắng nghe trên `127.0.0.1`. Tạo 13 bảng và view theo cấu trúc trong Git, không nạp các dòng dữ liệu mẫu. Dùng profile `dev`, tắt Flyway và chạy riêng lớp test bằng lệnh Maven ở trên. Đã dừng MySQL và dọn các thư mục thử sau khi chạy.

| Giờ chạy Maven ngày 13/12/2026 | Cổng MySQL | Điều chỉnh và kết quả |
|---|---:|---|
| 21:18:03–21:18:30 | 50999 | Tìm nhà cung cấp theo `licenseNo`. Cả 12 ca bắt đầu chạy nhưng đều nhận HTTP 400 khi tạo sản phẩm với `MAT` hoặc `THUONG`. |
| 21:19:04–21:19:29 | 51369 | Sửa dữ liệu sản phẩm, ô kho và một số bước gọi API. 1 ca đạt, 11 ca không đạt. Các ca còn dùng chung mã lô, trong khi MySQL yêu cầu mã duy nhất. |
| 21:20:48–21:21:14 | 52551 | Tạo mã lô riêng theo SKU, dùng các vai trò và luồng xử lý hiện có. 11 ca đạt, 1 ngoại lệ khi hủy đơn. |
| 21:21:47–21:22:15 | 63726 | Lặp lại cùng bản test trên database mới. Kết quả giống lượt trước. Kiểm tra thêm trạng thái đơn và số dư sau ngoại lệ. |

Hai lượt cuối dùng cùng bản test tạm có SHA-256 `a37fce15c6b0cfc08fca3246473a27c4b4a2f01ac740a2a04d6f4a4529c18341`. Maven Surefire ghi `Tests run: 12, Failures: 0, Errors: 1, Skipped: 0` và `BUILD FAILURE` ở mỗi lượt. Bản tạm này chỉ phục vụ đối chiếu lịch sử.

**Phạm vi đối chiếu.** Bản tạm giữ tên 12 phương thức nhưng thay đổi một số bước và tiêu chí theo API hiện có. Không cộng 11 ca này vào 127 ca đạt khi build. Chưa kiểm chứng quyền riêng của nhà cung cấp, điều phối xe theo lịch và hãng vận tải, luồng trả hàng sau giao hoặc xác nhận nhập và ghi sổ qua hai API riêng.

### Ca 12 · Đối soát bản tạm lúc 21:22

**Kết quả nghiệp vụ đã được xác nhận.** Đơn đã lấy hàng và đóng gói phải được giữ nguyên khi có yêu cầu hủy trực tiếp. Ở lượt 21:22, quản lý gọi `POST /api/v1/outbound-orders/22/cancel`. Truy vấn sau lỗi cho thấy giao dịch đã hoàn tác, đơn không lưu lý do hủy và không có dòng nào vi phạm ràng buộc số lượng.

| Chỉ tiêu | Trước khi hủy | Sau khi hủy |
|---|---:|---:|
| Trạng thái đơn | `PACKED` | `PACKED` |
| Tồn thực | 10 | 10 |
| Đã lấy | 8 | 8 |
| Giữ trên dòng đơn | 8 | 8 |
| Giữ trong tồn kho | 8 | 8 |

Đơn đối chứng cũng yêu cầu 8 đơn vị nhưng chưa lấy hàng. Sau khi hủy, trạng thái là `CANCELLED`, tồn thực vẫn là 10 và số giữ về 0.

**Kết quả kỹ thuật của bản tạm.** Trong bản tạm, `pickedCancellationCannotConsumeReservedStock` kỳ vọng HTTP 200 và `CANCELLED`. Kỳ vọng này chưa phản ánh quy tắc vừa xác nhận. [Hàm hủy đơn](../../warehouse/src/main/java/com/warehouse/service/impl/OutboundOrderServiceImpl.java) đặt `qty_reserved` về 0 khi `qty_picked` vẫn là 8. MySQL chặn cập nhật theo [ràng buộc trong schema](../../backupdata.sql) `ck_outitem_qty` (`qty_picked <= qty_reserved`). MockMvc ghi `ServletException` do `JpaSystemException`. Chưa quan sát được phản hồi HTTP từ chối có kiểm soát. Maven ghi 1 lỗi thực thi ở lượt này. Bản `0504662` kiểm tra trực tiếp việc hoàn tác.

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
| Kiểm thử | Kiểm tra thông báo từ chối hủy, xác nhận trả hàng và duyệt hủy lại khi có hỗ trợ. Thử giao diện trong trình duyệt theo [bộ hồi quy](../test/ui/regression.md). |
| Demo bên ngoài | Chưa có URL hoặc xác nhận từ người chấm. Chỉ ghi đạt sau khi người chấm mở được URL, đăng nhập bằng tài khoản riêng và kiểm tra đúng quyền. Ghi SHA, thời điểm và hạn thu hồi. |

Khi chuyển lỗi, ghi các bước tái hiện và kết quả đã che thông tin nhạy cảm vào [phiếu chuyển lỗi](../test/ui/bug-handoff.md).
