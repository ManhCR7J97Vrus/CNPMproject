# Hướng dẫn triển khai trên máy sạch

[Bàn giao](README.md) · [Kết quả kiểm tra](verification.md) · [Sao lưu và khôi phục](backup-restore.md)

Áp dụng cho `79b6300cd0f8acbf2d8a326b35639847e0b4a669`. Đã [chạy JAR trực tiếp với MySQL tạm](verification.md) trên Windows. Quy trình Docker Compose bên dưới mới được kiểm tra cấu hình, chưa chạy container. Phải được phép trước khi dựng môi trường, vì lần khởi động đầu sẽ tạo volume, nạp dữ liệu và có thể tạo tài khoản.

## 1. Chuẩn bị và chọn phiên bản

Cần Git, Docker Engine với Linux containers, Compose v2 và BuildKit. Lần đầu cần truy cập kho image và kho Maven. Java, Maven và MySQL chạy trong container. Giao diện HTML/CSS/JS do Spring Boot phục vụ, không cần cài Node.js.

Dùng thư mục mới trên máy thử, không chạy các lệnh chuyển phiên bản trong thư mục đang phát triển. Các ví dụ dùng PowerShell 7, trừ đoạn ghi rõ Bash.

```powershell
git --version
docker version
docker compose version
docker context show
git clone https://github.com/ManhCR7J97Vrus/CNPMproject.git CNPMproject-qa
cd CNPMproject-qa
git switch --detach 79b6300cd0f8acbf2d8a326b35639847e0b4a669
git rev-parse HEAD
git status --short
```

Dừng nếu phiên bản sai, thư mục có thay đổi, Docker không trả thông tin Server hoặc context trỏ vào máy dùng chung chưa được phép. Đứng tại gốc repo, nơi có [compose.yaml](../../compose.yaml), [backupdata.sql](../../backupdata.sql) và [warehouse/Dockerfile](../../warehouse/Dockerfile). Bản này không cần script chạy riêng hoặc SQL nâng cấp thứ hai.

## 2. Cô lập lần thử

Tên dự án mặc định là `cnpmproject`. Dùng tên riêng ngay cả khi clone vào thư mục mới vì tên volume phụ thuộc vào tên dự án. Ví dụ dưới đây dùng `cnpm-ha-01`, mạng `cnpm-ha-01_default` và volume `cnpm-ha-01_mysql_data`.

```powershell
docker compose ls -a
docker ps -a --filter "label=com.docker.compose.project=cnpm-ha-01"
docker volume ls --filter "name=cnpm-ha-01_mysql_data"
docker network ls --filter "name=cnpm-ha-01_default"
```

Nếu đã có tài nguyên cùng tên, chọn tên khác và thay đồng bộ trong mọi lệnh, kể cả lệnh dừng và sao lưu. Không dọn volume để làm trống máy. Kiểm tra các biến `COMPOSE_FILE`, `COMPOSE_PROJECT_NAME`, `APP_*` và `WAREHOUSE_*` của terminal để tránh kế thừa cấu hình dự án khác.

## 3. Cấu hình trước khi khởi động

Đọc [.env.example](../../.env.example) để biết tên biến. Người vận hành có thể đặt biến trong phiên terminal hoặc dùng tệp `.env` riêng cạnh Compose. Không ghi mật khẩu vào lệnh, ảnh, log bàn giao hoặc Git. Chọn mật khẩu riêng cho database và cho tài khoản ứng dụng ngay **trước khi khởi tạo**. Các giá trị mẫu trong repo là công khai.

| Biến trên máy chạy Compose | Mặc định hoặc cách chọn | Tác động |
|---|---|---|
| `APP_BIND_ADDRESS` | `127.0.0.1` | Giữ ứng dụng trên máy thử. Không mở mọi giao diện mạng để thay cho giải pháp demo có kiểm soát. |
| `APP_PORT` | `8090` | Cổng phía máy chủ. Nếu đang bận, chọn `8091` và đổi URL kiểm tra. |
| `WAREHOUSE_DB_NAME` | `warehouse_db` | Cùng giá trị cho `MYSQL_DATABASE` và `DB_NAME`. |
| `WAREHOUSE_DB_USER` | `warehouse` | Tài khoản ứng dụng của MySQL, ánh xạ sang `MYSQL_USER` và `DB_USER`. Không dùng root. |
| `WAREHOUSE_DB_PASSWORD` | Tự đặt riêng | Compose cấp cùng giá trị cho hai dịch vụ. Thay biến không đổi mật khẩu trên volume cũ. |
| `WAREHOUSE_ADMIN_PASSWORD` | Từ 8 ký tự, tối đa 72 byte UTF-8 | Dùng cho các tài khoản còn thiếu do ứng dụng tạo lúc khởi động. Không đặt lại mật khẩu tài khoản cũ. |
| `WAREHOUSE_DEMO` | `true` | Cho tạo thêm tài khoản mẫu. Đặt `false` để chỉ khởi tạo quản trị viên nếu thiếu. Không vô hiệu hóa tài khoản sẵn có. |
| `JWT_EXPIRATION_SECONDS` | `3600` | Thời hạn JWT, đơn vị giây. Dùng số nguyên dương. |

**Lưu ý về khóa JWT.** [application-dev.yml](../../warehouse/src/main/resources/application-dev.yml) có giá trị ngẫu nhiên dự phòng. Dù tệp mẫu có nhắc `JWT_SECRET`, Compose tại SHA này không truyền biến đó cho `app`. Đặt khóa ở máy chủ hoặc trong `.env` không giữ được phiên qua lần khởi động ứng dụng. Hãy đăng nhập lại. Nếu chạy Java trực tiếp, khóa do tiến trình Java nhận phải là Base64 giải mã ra ít nhất 32 byte.

**Cấu hình bên trong container.** Compose đặt `SPRING_PROFILES_ACTIVE=dev`, `SERVER_PORT=8090`, `DB_HOST=mysql`, `DB_PORT=3306` và `WAREHOUSE_ADMIN_USERNAME=demo_admin`. MySQL dùng `MYSQL_RANDOM_ROOT_PASSWORD=yes` và `MYSQL_ROOT_HOST=localhost`. Không phát tán log khởi tạo vì có thể chứa mật khẩu root. Tài khoản root của MySQL khác với quản trị viên web.

## 4. Khởi động và xác minh

Chạy lần lượt sau khi được phê duyệt. Dừng tại bước báo lỗi. Không đăng nguyên kết quả `docker compose config` vì có thể lộ giá trị đã nội suy.

```powershell
docker compose -p cnpm-ha-01 config --quiet
docker compose -p cnpm-ha-01 config --services
docker compose -p cnpm-ha-01 up -d --build
docker compose -p cnpm-ha-01 ps -a
docker compose -p cnpm-ha-01 logs --tail=80 app
docker compose -p cnpm-ha-01 port app 8090
```

1. Compose phải liệt kê `mysql` và `app`. [Dockerfile](../../warehouse/Dockerfile) build bằng `maven:3.9-eclipse-temurin-17`, cache `/root/.m2` và chạy `mvn -B -ntp -DskipTests package`. Build bỏ qua việc chạy test. Giai đoạn chạy dùng `eclipse-temurin:17-jre` và UID/GID `10001:10001` để chạy `/app/warehouse.jar`. [pom.xml](../../warehouse/pom.xml) khai báo Spring Boot 3.5.16.
2. Trên thư mục dữ liệu trống, image `mysql:8.4` nạp duy nhất `/docker-entrypoint-initdb.d/01-backupdata.sql` từ tệp mẫu gắn chỉ đọc. Không tự nhập lại dump. Profile `dev` tắt Flyway và đặt Hibernate `ddl-auto=none`.
3. Chờ `mysql` báo `healthy`. Phép kiểm TCP dùng tài khoản ứng dụng để truy vấn `shipments.driver_user_id`, `supplier_products` và `users` với `LIMIT 0`. Chu kỳ 5 giây, thời gian chờ 5 giây, 30 lần thử lại, giai đoạn đầu 20 giây. `app` phụ thuộc `service_healthy` và không có healthcheck riêng.
4. Chờ log `Started WarehouseApplication`. Kiểm tra từ chính máy chạy Docker bằng cổng trả về ở trên.

```powershell
curl.exe -i http://127.0.0.1:8090/api/v1/health
curl.exe -i http://127.0.0.1:8090/api/v1/inventory
```

Trên Linux/macOS dùng `curl` thay `curl.exe`. Mong đợi health trả 200 và `{"status":"UP"}`, còn inventory thiếu JWT trả 401. [Health](../../warehouse/src/main/java/com/warehouse/controller/AuthController.java) chỉ trả trạng thái tĩnh. Cần đăng nhập và đọc dữ liệu thật để xác minh đường kết nối tới MySQL.

## 5. Cấp tài khoản dùng thử

Mở `http://localhost:8090/` trên máy chạy ứng dụng. Các tên dưới đây lấy từ [AccountBootstrap](../../warehouse/src/main/java/com/warehouse/service/impl/AccountBootstrap.java), đều đã đăng nhập được qua API ở lần chạy JAR với dữ liệu thử. Ứng dụng bỏ qua tên đã có, không phân biệt hoa thường. Tài khoản `admin` có sẵn trong dump độc lập với `demo_admin`.

| Tên dự kiến | Vai trò | Phép thử đề xuất |
|---|---|---|
| `demo_admin` | ADMIN | Mở danh sách người dùng và kiểm tra trạng thái tài khoản. |
| `manager` | MANAGER | Đọc tồn và báo cáo nhập xuất tồn. Truy cập quản trị tài khoản phải bị từ chối. |
| `staff` | STAFF | Đọc tồn. API báo cáo quản lý phải trả 403. |
| `customer`, `customer2` | CUSTOMER | Xem đơn của mình. Chỉ thử truy cập chéo khi có đơn thử thuộc hai tài khoản. |
| `driver` | DRIVER | Xem chuyến của mình qua `GET /api/v1/shipments/mine`. Danh sách trống có thể do chưa được phân công. |

### Chạy bộ kiểm thử MySQL

Dùng bản [`0504662`](https://github.com/ManhCR7J97Vrus/CNPMproject/commit/05046628124f1889639c362faa348b6b272abb06) thay cho bản `79b6300` ở mục 1 khi kiểm tra [WarehouseWorkflowTest.java](../../warehouse/src/test/java/com/warehouse/controller/WarehouseWorkflowTest.java). Trong thư mục `warehouse` của bản xuất riêng, chạy `mvn test` để kiểm tra toàn bộ hoặc `mvn -Dtest=WarehouseWorkflowTest test` để chạy 12 ca tích hợp.

Trước khi chạy, chuẩn bị MySQL 8.4 tạm có cấu trúc bảng và view theo `backupdata.sql`. Đặt `WAREHOUSE_MYSQL_TEST=true` và các biến `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD` trong phiên thử. Kiểm tra cả `DB_URL` và `SPRING_DATASOURCE_URL` vì chúng có thể thay đổi đích kết nối. Chỉ dùng tài khoản có quyền trên schema thử. Không dùng database đang phục vụ.

Lớp test dùng profile `dev`, tắt Flyway, tạo tài khoản và dữ liệu riêng mỗi lượt. Tên schema phải có dạng `*_test`, `test_*` hoặc `qa_*`, ví dụ `warehouse_test`. Kiểm tra tên chỉ giúp tránh chọn nhầm. Dữ liệu thử vẫn còn sau mỗi lần chạy cho đến khi dọn môi trường tạm.

Nếu thiếu cờ kích hoạt, Maven có thể báo thành công khi bỏ qua cả 12 ca. Kiểm tra số ca thực chạy và `Skipped` theo [biên bản](verification.md). Lỗi đăng nhập `admin` ở bản cũ không cần xử lý bằng cách đổi mật khẩu trong dữ liệu mẫu.

Khi `WAREHOUSE_DEMO=true`, các tài khoản tự tạo dùng chung mật khẩu khởi tạo, kể cả quản trị viên. **Không gửi mật khẩu này cho người chấm.** Để cấp quyền riêng trong môi trường được duyệt, quản trị viên mở **Tài khoản → Tạo tài khoản**, nhập tên đăng nhập, họ tên, mật khẩu riêng và chọn vai trò tối thiểu. Chọn STAFF nếu chỉ cần tra tồn, MANAGER nếu cần xem báo cáo. Thử lại từ cửa sổ riêng tư, giao thông tin qua kênh riêng và bỏ chọn **Hoạt động** khi hết thời gian chấm. Đối chiếu [ma trận quyền](../ui/role-matrix.md).

## 6. Vận hành và dừng

| Mục đích | Lệnh hoặc điều kiện |
|---|---|
| Kiểm tra dịch vụ | `docker compose -p cnpm-ha-01 ps -a` |
| Xem lỗi cục bộ | `docker compose -p cnpm-ha-01 logs --tail=80 mysql app`. Che giá trị nhạy cảm trước khi chia sẻ. |
| Thử đăng nhập lại sau khi khởi động ứng dụng | `docker compose -p cnpm-ha-01 restart app` |
| Tạm dừng và tiếp tục | `docker compose -p cnpm-ha-01 stop` rồi `docker compose -p cnpm-ha-01 start` |
| Áp dụng lại cấu hình trên môi trường thử | `docker compose -p cnpm-ha-01 up -d --build` rồi kiểm tra lại. `restart` đơn thuần không cập nhật biến mới. |
| Kết thúc lần thử, giữ dữ liệu | `docker compose -p cnpm-ha-01 down`. Không thêm `-v`. Ghi tên volume trước khi dừng. |

Chỉ chạy một instance `app` với profile này. [StockWriteLock](../../warehouse/src/main/java/com/warehouse/service/impl/StockWriteLock.java) khóa ghi trong tiến trình khi bật chế độ local. Nếu cần quay lại bản chạy trước, dừng thử nghiệm, đối chiếu SHA và khả năng tương thích schema. Giữ volume nguồn nguyên trạng và thử phục hồi ở [đích độc lập](backup-restore.md) trước mọi quyết định chuyển dữ liệu.

## 7. Xử lý sự cố

| Hiện tượng | Kiểm tra theo thứ tự |
|---|---|
| CLI có Compose nhưng không khởi động được | Xem `docker version` có Server, context đang dùng, Linux containers, quyền tải image và truy cập Maven. Chạy được `config` không chứng minh Engine sẵn sàng. |
| Báo cổng đã dùng | Đổi `APP_PORT`, áp dụng lại Compose và dùng cổng mới. Không đổi `DB_PORT` để xử lý lỗi HTTP. |
| MySQL unhealthy hoặc Access denied | Kiểm tra mount SQL, log khởi tạo, tên volume và thông tin lần tạo đầu. Volume cũ có thể thiếu bảng hoặc dùng mật khẩu khác. Dừng nếu nghi nạp dở, không chạy lại dump lên dữ liệu cũ. |
| Health 200 nhưng danh sách tồn lỗi | Kiểm tra token, vai trò, log `app` và quyền truy vấn MySQL. Cổng 3306 không publish ra máy chủ. |
| 401 sau khi restart hoặc không đăng nhập được | Đăng nhập lại, kiểm tra trạng thái tài khoản và mật khẩu lúc tạo. Đổi biến bootstrap không đặt lại mật khẩu. |
| 403 hoặc 404 | Kiểm tra vai trò và chủ sở hữu đơn hoặc chuyến. Không dùng quyền quản trị để bỏ qua phép kiểm. |
| Không thấy kiểm kê | SHA này thiếu API và UI kiểm kê. Không tự thêm bảng hoặc chạy migration. Đối chiếu [hồ sơ thiết kế](../database/README.md). |

Tham khảo [mạng mặc định của Compose](https://docs.docker.com/compose/how-tos/networking/) và [phạm vi của lệnh down](https://docs.docker.com/reference/cli/docker/compose/down/).
