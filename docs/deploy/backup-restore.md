# Sao lưu và khôi phục thử MySQL 8.4

[Bàn giao](README.md) · [Triển khai](deployment-guide.md) · [Biên bản](verification.md)

**Đã sao lưu và phục hồi thử ngày 13/12/2026** với bản `79b6300`. Hai tiến trình MySQL 8.4.11 dùng thư mục dữ liệu riêng trên Windows. Bản sao khớp SHA-256 sau khi chuyển. Dữ liệu 13 bảng và kết quả đọc qua ứng dụng khớp nguồn. Xem [số đo và kết quả thực tế](verification.md).

Các lệnh Docker bên dưới là hướng dẫn cho lần chạy bằng container. Lần thử dùng trực tiếp `mysqldump` với các tùy chọn ở mục 2 và `mysql` qua TCP trên `127.0.0.1`. Chưa kiểm chứng thao tác chuyển tệp và gắn volume bằng Docker. Chỉ thực hiện trên nguồn và đích đã được phép. Không ghi đè database đang phục vụ.

## 1. Xác định đúng dữ liệu

- **Nguồn** là dịch vụ `mysql` của một môi trường thử đã được phê duyệt. Ví dụ dùng dự án Compose `cnpm-ha-01`, database `warehouse_db`, người dùng `warehouse`. Thay đúng các tên này nếu người vận hành đã chọn tên khác.
- **Đích** là một container MySQL mới, không có cổng công bố, không dùng mạng hoặc volume của dự án và không khởi động Spring Boot. Không dùng dịch vụ `mysql` của nguồn làm đích.
- `backupdata.sql` trong Git là dữ liệu khởi tạo có lệnh xóa bảng. Tệp này không chứa thay đổi phát sinh sau khi chạy. Volume lưu dữ liệu qua lần khởi động nhưng không thay thế bản sao độc lập.
- Bản sao logic dưới đây chỉ gồm schema và dữ liệu của một database. Nó không lưu image, cấu hình Compose, tài khoản máy chủ MySQL, khóa JWT hoặc nhật ký phục hồi theo thời điểm. Tài khoản ứng dụng trong bảng `users` vẫn có trong dump.

Các lệnh sau dùng PowerShell 7. Thực hiện từng bước và dừng khi lệnh lỗi. Chọn mã lượt duy nhất thay cho `ha01`. Thư mục sao lưu phải nằm ngoài Git, có kiểm soát truy cập và đủ dung lượng.

## 2. Ghi mốc nguồn và tạo bản sao

1. Xác nhận SHA, Docker context, project, container và volume. Đối chiếu tên mount với `cnpm-ha-01_mysql_data`. Nếu khác dự kiến, dừng để xác minh. Không in toàn bộ `docker inspect` vì có thể chứa bí mật.

```powershell
git rev-parse HEAD
docker context show
docker compose -p cnpm-ha-01 ps -a
$src = docker compose -p cnpm-ha-01 ps -q mysql
if (!$src -or $LASTEXITCODE -ne 0) { throw 'Không tìm thấy MySQL nguồn' }
docker inspect --format '{{range .Mounts}}{{.Name}} {{.Destination}}{{println}}{{end}}' $src
docker compose -p cnpm-ha-01 exec mysql mysql -u warehouse -p warehouse_db
```

2. Nhập mật khẩu MySQL qua lời nhắc. Ghi số liệu ở mục 4, rồi thoát bằng `exit`. Chọn khung giờ không có ghi mới để so sánh số liệu trước và sau. Không đổi schema trong lúc dump. Nếu chưa thể ổn định dữ liệu, ghi rõ giới hạn của phép so sánh.
3. Dùng thư mục mới, không ghi đè bản sao cũ. Tạo dump bằng client trong container, sau đó chép nguyên byte ra máy chủ. Cách này tránh đổi mã hóa SQL qua chuyển hướng văn bản trong PowerShell.

```powershell
$folder = Join-Path ([Environment]::GetFolderPath('MyDocuments')) 'CNPM-backup-ha01'
if (Test-Path -LiteralPath $folder) { throw 'Chọn thư mục mới' }
New-Item -ItemType Directory -Path $folder -ErrorAction Stop
$file = Join-Path $folder 'warehouse-ha01.sql'
docker compose -p cnpm-ha-01 exec mysql mysqldump -u warehouse -p --single-transaction --quick --skip-lock-tables --no-tablespaces --set-gtid-purged=OFF --default-character-set=utf8mb4 --result-file=/tmp/warehouse-ha01.sql warehouse_db
if ($LASTEXITCODE -ne 0) { throw 'Dump lỗi, không sử dụng tệp dở dang' }
docker compose -p cnpm-ha-01 cp mysql:/tmp/warehouse-ha01.sql "$file"
if ($LASTEXITCODE -ne 0 -or (Get-Item -LiteralPath $file -ErrorAction Stop).Length -eq 0) { throw 'Bản sao chưa hợp lệ' }
Get-Item -LiteralPath $file | Select-Object Name, Length
Get-FileHash -LiteralPath $file -Algorithm SHA256
```

`--single-transaction` phù hợp với 13 bảng InnoDB tại SHA này. `--no-tablespaces` bỏ phần định nghĩa tablespace. Không thêm `--databases` hoặc `--all-databases` để có thể chọn database đích riêng. Nếu thiếu quyền đọc bảng, view hoặc trigger, dừng và chuyển cho quản trị database. Không tự nâng quyền hoặc bỏ qua lỗi. Nếu phiên bản mới phát sinh routine hoặc event, cần rà lại phạm vi dump trước khi áp dụng. Xem [tùy chọn mysqldump 8.4](https://dev.mysql.com/doc/refman/8.4/en/mysqldump.html).

Ghi tên file, thời gian, SHA mã nguồn, phiên bản MySQL, kích thước, SHA-256 và người giữ vào sổ bàn giao nội bộ. Mã hóa bản sao khi lưu và chuyển, kiểm tra lại mã băm khi nhận. Sau khi xác nhận bản sao an toàn, người quản trị xử lý riêng tệp tạm trong container theo quy định lưu giữ. Không gửi dump lên Git hoặc đính vào biên bản công khai.

## 3. Khôi phục thử ở đích độc lập

**Điều kiện bắt buộc.** Có chấp thuận cho lần diễn tập này, tệp được tin cậy và SHA-256 khớp giá trị đã lưu ở nguồn. Rà soát tệp để phát hiện `USE`, `CREATE DATABASE`, tên schema ghi cố định hoặc câu lệnh ngoài phạm vi. Nếu có, dừng để kiểm tra thủ công. Không chỉnh dump gốc.

Mở phiên PowerShell 7 riêng, đặt `$file` bằng đường dẫn tuyệt đối tới bản sao đã kiểm tra. Dùng đúng image MySQL 8.4 của lượt sao lưu nếu có digest. Ví dụ dưới đây dùng tag của Compose. Tránh ghi đè biến môi trường đã tồn tại.

```powershell
$expected = (Read-Host 'SHA-256 đã lưu từ nguồn').Trim()
if ($expected -notmatch '^[0-9a-fA-F]{64}$' -or (Get-FileHash -LiteralPath $file -Algorithm SHA256 -ErrorAction Stop).Hash -ne $expected) { throw 'Sai mã băm, dừng phục hồi' }
$dst = 'cnpm-restore-ha01'
docker ps -a --filter "name=$dst"
```

Nếu đã có container tên này, chọn tên mới. Bước sau yêu cầu Docker tạo volume ẩn danh mới cho `/var/lib/mysql`. Không gắn thư mục khởi tạo hoặc dữ liệu từ máy nguồn. Mật khẩu root tạm chỉ dành cho container thử. Người có quyền quản lý Docker có thể đọc môi trường của container, vì vậy chỉ chạy trên máy thử tin cậy.

```powershell
if (Test-Path Env:MYSQL_ROOT_PASSWORD) { throw 'Dùng phiên riêng chưa đặt biến root' }
$bytes = [byte[]]::new(32)
[Security.Cryptography.RandomNumberGenerator]::Fill($bytes)
$env:MYSQL_ROOT_PASSWORD = [Convert]::ToBase64String($bytes)
try {
  $id = docker run -d --name $dst --network none --mount type=volume,destination=/var/lib/mysql -e MYSQL_ROOT_PASSWORD -e MYSQL_ROOT_HOST=localhost -e MYSQL_DATABASE=warehouse_restore mysql:8.4
  if ($LASTEXITCODE -ne 0 -or !$id) { throw 'Không tạo được đích mới' }
} finally {
  Remove-Item Env:MYSQL_ROOT_PASSWORD
}
docker inspect --format '{{.Name}} {{.HostConfig.NetworkMode}} {{range .Mounts}}{{.Name}} {{.Destination}}{{end}}' $id
```

Xác nhận tên đích, mạng `none` và volume **khác nguồn**. Dùng ID vừa tạo, không thay bằng ID dịch vụ dự án. Chờ máy chủ hoàn tất khởi tạo. Truy vấn TCP trên loopback trong container giúp tránh nạp dữ liệu khi MySQL đang chạy tạm để khởi tạo.

```powershell
docker exec $id mysqladmin --protocol=TCP -h 127.0.0.1 --connect-timeout=3 ping
if ($LASTEXITCODE -ne 0) { throw 'MySQL chưa sẵn sàng' }
docker exec $id sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql --protocol=SOCKET -uroot warehouse_restore -e "SELECT DATABASE(), VERSION(), COUNT(*) FROM information_schema.tables WHERE table_schema=DATABASE()"'
```

Chỉ đi tiếp nếu lệnh trả `warehouse_restore`, phiên bản phù hợp và số đối tượng bằng **0**. Lệnh `ping` chỉ kiểm tra máy chủ có phản hồi. Truy vấn sau đó dùng socket nội bộ để xác minh quyền và đích. Không mở quyền root từ xa. Chỉ dùng biến mật khẩu của tiến trình con bên trong đích thử biệt lập, không ghi giá trị thật vào lệnh.

```powershell
docker cp "$file" "${id}:/tmp/restore-ha01.sql"
if ($LASTEXITCODE -ne 0) { throw 'Chưa chuyển được bản sao' }
docker exec $id sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql --default-character-set=utf8mb4 -uroot warehouse_restore < /tmp/restore-ha01.sql'
if ($LASTEXITCODE -ne 0) { throw 'Khôi phục lỗi, cách ly đích để kiểm tra' }
docker exec -it $id sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -uroot warehouse_restore'
```

Không dùng `--force` để bỏ qua lỗi. View `v_inventory_available` trong Git khai báo `DEFINER=root@localhost` và `SQL SECURITY INVOKER`. Nếu gặp lỗi quyền tạo view hoặc thiếu definer, ghi nguyên mã lỗi đã che dữ liệu và nhờ quản trị viên đánh giá. Không cấp quyền bổ sung trên nguồn. Xem [nạp lại bản sao SQL](https://dev.mysql.com/doc/refman/8.4/en/reloading-sql-format-dumps.html) và [quyền của đối tượng lưu trữ](https://dev.mysql.com/doc/refman/8.4/en/stored-objects-security.html).

## 4. Đối soát bằng truy vấn chỉ đọc

Chạy cùng bộ truy vấn ở mốc nguồn và đích. Ghi kết quả theo từng lượt, kể cả khi các số khác dữ liệu mẫu. Nếu tài khoản nguồn không có đủ quyền xem metadata, nhờ người quản trị kiểm tra thay.

```sql
SELECT DATABASE(), VERSION();
SELECT table_type, COUNT(*) FROM information_schema.tables
WHERE table_schema = DATABASE() GROUP BY table_type;
SELECT COUNT(*) AS foreign_keys FROM information_schema.referential_constraints
WHERE constraint_schema = DATABASE();
SELECT COUNT(*) AS inventory_rows, SUM(qty_on_hand) AS on_hand,
       SUM(qty_reserved) AS reserved FROM inventory;
SELECT COUNT(*) AS invalid_rows FROM inventory
WHERE qty_on_hand < 0 OR qty_reserved < 0 OR qty_reserved > qty_on_hand;
SELECT COUNT(*) AS movement_rows, MAX(movement_id) AS last_id FROM inventory_movements;
SELECT COUNT(*) AS accounts FROM users;
SELECT COUNT(*) AS links FROM supplier_products;
SELECT driver_user_id FROM shipments LIMIT 0;
SELECT * FROM v_inventory_available LIMIT 0;
SELECT batch_id, location_id, qty_on_hand, qty_reserved
FROM inventory ORDER BY batch_id, location_id;
```

**Tiêu chí đạt** gồm mã băm tệp khớp, lệnh nhập thành công, bảng và view truy vấn được, không có dòng tồn sai, số liệu nguồn và đích khớp cả tổng lẫn từng cặp lô và ô. Với dữ liệu đã thay đổi, dùng số đo tại thời điểm sao lưu. Không lấy các con số trong dump mẫu thay cho số đo nguồn. Việc so khớp này chưa thay cho kiểm thử ứng dụng.

## 5. Xử lý sau diễn tập

- Nếu sai số liệu hoặc thiếu view, giữ nguyên nguồn, ghi mã lỗi và mốc thời gian. Không thử nạp lần hai vào đích dở dang. Xin duyệt lại trước khi thử với đích mới.
- Ghi thời lượng, mã bản sao, kết quả truy vấn và quyết định vào [biên bản](verification.md). Khi kết thúc, chỉ dừng đúng container thử bằng `docker stop $id` sau khi đối chiếu ID. Việc xóa container, volume ẩn danh và tệp nhạy cảm cần theo quyết định lưu giữ của người phụ trách.
- Phục hồi hệ thống đang phục vụ là một thay đổi riêng. Cần duyệt thời điểm cắt ghi, bản sao mới nhất, kiểm tra quyền ứng dụng, phương án chuyển sang đích đã kiểm tra và đường quay lại nguồn. Tài liệu này không thực hiện chuyển đổi đó.
