# Quy trình sao lưu và khôi phục database

Nguyễn Hữu Phương soạn ngày 13/12/2026. Đây là quy trình đề xuất cho schema hiện có của CNPMproject. Người dùng chỉ cho phép thử cài mới trong đợt này. Chưa thực hiện sao lưu hoặc khôi phục.

## Chuẩn bị

Chốt database nguồn, môi trường đích và người cho phép thao tác. Ghi SHA ứng dụng, phiên bản MySQL, thời gian và tên schema. Dùng MySQL client tương thích bản server 8.4. Xác nhận đích khôi phục là database thử riêng, có tên Compose project và volume khác môi trường nguồn.

Trước khi sao lưu, ghi số lượng bảng, tổng số phiếu nhập và xuất, số dòng tồn, tổng tồn thực và giữ chỗ. Chọn một mã lô như MI2509-A để ghi nhận tồn theo ô và lịch sử. Với nguồn đang được ghi dữ liệu, cần thống nhất mốc đối soát để số tổng phản ánh cùng một thời điểm.

## Sao lưu đề xuất với Compose

Dùng mysqldump trong container mysql của môi trường nguồn. Các lệnh mẫu dưới đây tạo bản sao ở /tmp của container, rồi sao chép về máy. Chỉ thực hiện khi người dùng cho phép.

```powershell
docker compose exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_PASSWORD" mysqldump --single-transaction --quick --skip-lock-tables --no-tablespaces --set-gtid-purged=OFF -u "$MYSQL_USER" "$MYSQL_DATABASE" > /tmp/warehouse-backup.sql'
if ($LASTEXITCODE -ne 0) { throw 'Sao lưu thất bại. Không dùng file này để phục hồi.' }
$sourceContainer = docker compose ps -q mysql
docker cp "${sourceContainer}:/tmp/warehouse-backup.sql" "./warehouse-backup.sql"
if ($LASTEXITCODE -ne 0) { throw 'Không sao chép được bản sao lưu.' }
Get-FileHash -Algorithm SHA256 ./warehouse-backup.sql
```

Kiểm tra mã thoát của từng bước và độ lớn tệp, sau đó bảo quản file cùng checksum ngoài Git. Việc chuyển file bằng docker cp giữ nguyên byte và tránh thay đổi encoding qua chuyển hướng PowerShell. Bản dump chứa dữ liệu, kể cả mật khẩu băm. Không đưa file lên thư mục ảnh hoặc tài liệu công khai.

single-transaction tạo snapshot dữ liệu cho bảng InnoDB. Tránh thay đổi DDL trong lúc dump. Lệnh mẫu không xuất thủ tục, sự kiện hoặc cấu hình tài khoản MySQL. Snapshot đang đối chiếu có bảng và view. Nếu dự án bổ sung đối tượng khác, cần kiểm tra quyền và mở rộng phạm vi sao lưu.

## Khôi phục đề xuất

Chuẩn bị project Docker thử riêng, chỉ khởi động mysql và ghi rõ ID container đích. Chưa khởi động app để tránh tài khoản bootstrap hoặc thao tác người dùng làm lệch số liệu đối chiếu. Container đích phải dùng mật khẩu và schema của chính môi trường thử.

Sau khi đã xác nhận ID container đích bằng docker ps và project riêng, dùng Workbench Import hoặc sao chép dump vào container thử rồi nạp bằng mysql client. Không dùng lại tên hoặc ID container nguồn cho bước này.

Lệnh nạp dump có thể xóa bảng trùng tên trong schema đích. Chỉ thực hiện trên bản thử được cho phép. Dump gốc của repo có DROP TABLE nên không dùng để nâng cấp database có dữ liệu.

Kiểm tra tính tương thích của view và DEFINER trước khi chọn tài khoản phục hồi. Nếu mysql báo thiếu quyền, ghi lỗi và thống nhất tài khoản có quyền phù hợp. Không kết luận khôi phục đạt khi mới nhập được một phần bảng. Dữ liệu và ứng dụng cần được đối chiếu trước khi quyết định sử dụng bản phục hồi.

## Điều kiện nghiệm thu

| Phép đối chiếu | Điều kiện đạt |
|---|---|
| Checksum bản sao | Tệp sao chép giữ nguyên SHA256 |
| Đối tượng database | Đủ bảng và view như mốc sao lưu |
| Phiếu nhập và phiếu xuất | Số lượng và mã chứng từ được chọn khớp nguồn |
| Số dư | Tổng tồn thực, giữ chỗ và tồn theo lô/ô khớp cùng mốc |
| Nhật ký | Cùng giao dịch, mã chứng từ, người ghi và thời điểm |
| Ứng dụng | Đăng nhập trên bản phục hồi, mở tồn kho và báo cáo |
| Dữ liệu nguồn | Không thay đổi bởi các bước khôi phục thử |

Lưu ý AccountBootstrap có thể thêm tài khoản thiếu khi chạy app. So dữ liệu ngay sau khi nhập và ghi riêng thay đổi do ứng dụng khởi động.

## Bằng chứng cần bổ sung

Biên bản cần ghi người chạy, người kiểm tra chéo, môi trường nguồn/đích, SHA, phiên bản server, thời gian, checksum, kết quả nhập và các số đối chiếu. Kết quả hiện tại là **chưa thử sao lưu và khôi phục**. Cần hỏi người dùng trước khi thực hiện thao tác này.
