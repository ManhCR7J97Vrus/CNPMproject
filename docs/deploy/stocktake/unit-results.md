# US19 và US20 • Báo cáo kiểm thử đơn vị ngày 13/12/2026

Kiều Tiến Mạnh · [Bản Java đã kiểm tra](https://github.com/ManhCR7J97Vrus/CNPMproject/commit/a1d5420b1b5dbf8b995f32266d49cc3931b87876) · [Thiết kế và 26 kịch bản trong PR #17](https://github.com/ManhCR7J97Vrus/CNPMproject/pull/17)

## Kết quả

Biên dịch Java 17 với javac, bật lưu tên tham số và sử dụng các thư viện trong bộ nhớ đệm Maven. Chạy JUnit Platform 1.12.2 với Mockito và Byte Buddy agent trên Windows. Lọc WarehouseWorkflowTest khỏi lượt chạy vì lớp này cần MySQL. Đối chiếu nội dung 153 file Java với cây Git sau khi chuẩn hóa xuống dòng LF, tất cả đều khớp.

| Bản | Phát hiện | Chạy | Đạt | Thất bại | Bỏ qua trong bộ đã chọn |
|---|---:|---:|---:|---:|---:|
| bbb3751 | 127 | 127 | 127 | 0 | 0 |
| a1d5420 | 152 | 152 | 152 | 0 | 0 |

### Minh chứng từ JUnit Platform

```text
Test run finished after 6635 ms
[        22 containers found      ]
[        22 containers successful ]
[       152 tests found           ]
[         0 tests skipped         ]
[       152 tests started         ]
[         0 tests aborted         ]
[       152 tests successful      ]
[         0 tests failed          ]
```

| Bộ test mới | Số ca | Phạm vi |
|---|---:|---|
| [StocktakeServiceTest](../../../warehouse/src/test/java/com/warehouse/service/impl/StocktakeServiceTest.java) | 16 | Snapshot, dữ liệu sai, giữ chỗ, số đếm 0, thừa, thiếu, hủy, duyệt lặp, hai lô |
| [StocktakeGuardTest](../../../warehouse/src/test/java/com/warehouse/service/impl/StocktakeGuardTest.java) | 4 | Mô phỏng metadata, thiếu bảng, chặn theo ô, các đường ghi sổ |
| [StocktakeControllerTest](../../../warehouse/src/test/java/com/warehouse/controller/StocktakeControllerTest.java) | 5 | Spring Security áp dụng quyền trên phương thức controller cho 5 vai trò |

25 ca JUnit bao gồm các biến thể dữ liệu. 26 kịch bản ST trong PR #17 bao gồm cả IT và E2E nên số lượng có cách tính khác.

## Tình trạng bàn giao

| Story | Đã có | Cần xác minh trên bản tích hợp |
|---|---|---|
| US19 • KT-28 | Tạo, đọc, đếm, chốt số dư và bảo vệ ô trong các luồng ghi tồn | SQL hai bảng, ánh xạ JPA, hai phiếu đồng thời, nhập lô mới và chuyển ô trong khi đếm |
| US20 • KT-29 | Duyệt, hủy, đối chiếu lại số dư, ghi ADJUST, chặn duyệt lặp | Hai kết nối đồng thời, rollback nhiều dòng, phân quyền qua JWT thật, cách xử lý hàng hỏng |
| KT-30 và UI-16 | Có kịch bản | Chờ ghép UI và chạy xuyên suốt trên cùng SHA |

Ca hai lô sử dụng StockLedger thật với repository mô phỏng. Tổng tồn từ 15 xuống 13, giữ 2, một lần gọi ghi ADJUST −2. Ca một lô từ 10 xuống 8 kiểm tra lần duyệt tiếp theo bị từ chối và số lần ghi vẫn bằng một.

Bản gốc có 13 bảng. Cần hai bảng theo [hợp đồng của Thành](../../database/stocktake-api.md) cùng ràng buộc duy nhất cho ô đang mở. Với chế độ không kiểm tra schema lúc khởi động, API trả 501 nếu cùng thiếu hai bảng. Chế độ Hibernate validate cần có bảng trước khi khởi động. Việc nhận diện này mới được kiểm tra bằng mock. Không có lượt chạy ứng dụng, migration hoặc kiểm thử MySQL trong báo cáo này.

Mời Nguyễn Duy Hoàng kiểm tra chéo. Thành đối chiếu SQL và UI, Việt Anh kiểm tra KT-28–30 và Đăng kiểm tra UI-16. Chờ kết quả thực tế trước khi đánh dấu đạt.
