# Kiểm kê và duyệt điều chỉnh tồn • US19–US20

**Kiều Tiến Mạnh · Nhóm 19 · 13/12/2026**  
Phạm vi bàn giao là thiết kế backend, sơ đồ lớp và kịch bản kiểm thử. Hai story Must thuộc Sprint 3 đang chờ triển khai và nghiệm thu. Mốc đối chiếu [bbb3751](https://github.com/ManhCR7J97Vrus/CNPMproject/tree/bbb3751).

## Đọc theo một phiếu

1. [Dữ liệu](data.md) — chốt tồn và lượng giữ cho từng lô tại một ô.
2. [Sáu API](api.md) — xác định ai được tạo, nhập, đọc, duyệt hoặc hủy.
3. [Giao dịch](transactions.md) — tránh thay đổi số dư khi đếm và xử lý duyệt đồng thời.
4. [Kế hoạch kiểm thử](tests.md) — 26 ca, gồm kịch bản nhập 10, xuất 4, điều chỉnh −1.

## Sơ đồ lớp dự kiến

![Quan hệ giữa sản phẩm, lô, ô, tồn, phiếu, dòng và các dịch vụ](classes.svg)

[SVG nguồn có thể chỉnh sửa](classes.svg). Một dòng tham chiếu số dư qua lô và ô. Một phiếu chứa ít nhất một dòng. Mỗi phiếu có một người tạo, tối đa một người đếm và tối đa một người xử lý. Sơ đồ tập trung vào nghiệp vụ, tên lớp mới cần đối chiếu sau tích hợp.

## Đối chiếu mã và phụ thuộc

Bản [e020b71](https://github.com/ManhCR7J97Vrus/CNPMproject/blob/e020b71/warehouse/src/main/java/com/warehouse/service/impl/StocktakeServiceImpl.java) có quy tắc kiểm tra giữ chỗ và duyệt lại. [8662d2c](https://github.com/ManhCR7J97Vrus/CNPMproject/commit/8662d2c) gỡ luồng kiểm kê. Bản mới dùng COUNTING và SUBMITTED thay cho DRAFT và COUNTED. Luồng đếm lại, cách ly cũ cần được đối chiếu riêng.

| Người phối hợp | Bằng chứng cần có khi bàn giao |
|---|---|
| Thành | SQL hai bảng và UI cùng phiên bản, đối soát trước và sau điều chỉnh |
| Mạnh | API, kiểm soát ghi tồn, test tự động và sơ đồ cập nhật theo lớp thực tế |
| Hoàng | Review quyền, duyệt lặp và tương tác với giữ hàng |
| Việt Anh và Đăng | Kết quả MySQL KT-28–30 và UI-16 trên cùng SHA |
| Hào và Hồng Anh | Bàn giao khi ô đang kiểm kê, dựng mới và nâng cấp trên môi trường thử đã được duyệt |
| Phương | Ghi kết quả hai story và liên kết minh chứng. Mạnh kiểm tra chéo US01, US27 khi nhận hồ sơ |

## Hai dòng gửi Phương

| US | Tiêu chí | Việc đã làm | API hoặc tài liệu | Mã ca | Kết quả | Bằng chứng | SHA/PR triển khai | Kiểm tra chéo | Còn thiếu |
|---|---|---|---|---|---|---|---|---|---|
| US19 | 6, 8, 11–13 | Thiết kế chốt tồn, đếm và khóa ô | [API](api.md) | ST01–12, ST25–26 | Chặn | [Thiết kế](data.md) | Chưa có | Hoàng, chờ review | SQL, UI, backend, kết quả thật |
| US20 | 6, 8, 11–13 | Thiết kế duyệt, hủy và ghi sổ | [Giao dịch](transactions.md) | ST13–26 | Chặn | [Sơ đồ](classes.svg) | Chưa có | Hoàng, chờ review | Xử lý hàng hỏng, backend, test MySQL |

Các con số trong ví dụ là tiêu chí nghiệm thu. [Báo cáo của Việt Anh](../../test/mysql-workflows/README.md) ghi nhận 127 unit test đạt ở 79b6300 và 12 ca tích hợp chưa chạy được. Hai con số này thuộc bản cũ.
