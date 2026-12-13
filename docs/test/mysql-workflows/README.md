# Kiểm thử — Nguyễn Việt Anh

Phạm vi: Test Plan, kịch bản, dữ liệu, báo cáo thực thi, sổ lỗi, hồi quy cho unit và tích hợp MySQL. Ca giao diện nằm ở [`ui/`](ui/README.md) (Nguyễn Hải Đăng).

| Tài liệu | Nội dung |
|---|---|
| [`test-plan.md`](test-plan.md) | Phạm vi, môi trường, tiêu chí bắt đầu/kết thúc, phân loại lỗi, rủi ro |
| [`test-scenarios.md`](test-scenarios.md) | 30 kịch bản gắn US và test cụ thể; kịch bản chung 5 bước |
| [`test-data.md`](test-data.md) | Bộ dữ liệu DS-01…DS-09 |
| [`execution-report.md`](execution-report.md) | Báo cáo theo loại và SHA `79b6300`: unit 127/127 đạt, tích hợp chưa chạy được |
| [`defect-log.md`](defect-log.md) | Sổ lỗi: BUG-02 và BUG-03 đã tái hiện, BUG-01 nghi vấn, khoảng trống GAP-01…06 |
| [`regression-checklist.md`](regression-checklist.md) | Ca chạy lại trên bản cuối |
| [`evidence/`](evidence/README.md) | Surefire, ảnh (`evidence/79b6300/`) |

## Tình trạng (SHA `79b6300`, 13/12/2026)

- Unit: 127/127 đạt. Tích hợp: 0/12 chạy được. Không đặt profile `dev`: lỗi Flyway (BUG-02). Đặt `dev`: `@BeforeAll` đăng nhập `admin` bị 401 (BUG-03).
- BUG-01 (test gọi tài khoản/API không có trong mã) vẫn chỉ là nghi vấn, chưa kiểm chứng.
- E2E 5 bước chưa chạy. Kiểm kê và điều chỉnh tồn (US19–US20) chưa có mã nên bị chặn.

## Chạy khi đã có CSDL thử

```sh
# Chỉ trên schema thử đã dựng lại từ dump; không dùng CSDL đang chạy
cd warehouse
export DB_HOST=... DB_PORT=3306 DB_NAME=<schema-thử> DB_USER=... DB_PASSWORD=...
export WAREHOUSE_ADMIN_PASSWORD=...     # tối thiểu 8 ký tự
export WAREHOUSE_MYSQL_TEST=true
export SPRING_PROFILES_ACTIVE=dev      # bắt buộc, xem BUG-02
mvn clean verify
```

Sau đó đọc `target/surefire-reports/*.txt`, điền `execution-report.md`, và kiểm tra số `Skipped`. Chi tiết và cách xử lý profile ở `test-plan.md`, mục 4.
