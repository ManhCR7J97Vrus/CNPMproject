# Kiểm thử lại 12 ca tích hợp MySQL · 13/12/2026

**Nguyễn Hồng Anh · Nhóm 19** · [Biên bản và số liệu trước, sau khi hủy](../../deploy/verification.md)

**12/12 ca tích hợp đạt tại [`0504662`](https://github.com/ManhCR7J97Vrus/CNPMproject/commit/05046628124f1889639c362faa348b6b272abb06).** Hai lượt chạy toàn bộ trên cùng schema đều đạt 139/139, không lỗi và không bỏ qua ca nào. [File test hiện tại](../../../warehouse/src/test/java/com/warehouse/controller/WarehouseWorkflowTest.java) kiểm tra hoàn tác ở KT-23. Tên tài liệu giữ mốc mã ứng dụng ban đầu để bảo toàn liên kết.

| Mốc đối chiếu | Phạm vi |
|---|---|
| Ứng dụng `79b6300cd0f8acbf2d8a326b35639847e0b4a669` | Windows x64, JDK 17, Maven 3.9.11, MySQL 8.4.11 tạm, profile `dev`, Flyway tắt. Mỗi lượt dùng schema riêng. |
| [Bộ gốc tại 79b6300](https://github.com/ManhCR7J97Vrus/CNPMproject/blob/79b6300cd0f8acbf2d8a326b35639847e0b4a669/warehouse/src/test/java/com/warehouse/controller/WarehouseWorkflowTest.java) | 0/12 ca vào được thân phương thức do lỗi ở `@BeforeAll`. |
| Bản thử tạm trước `0504662` | Chỉ điều chỉnh `WarehouseWorkflowTest.java` ngoài repo. Hai lượt kết thúc lúc 21:21:14 và 21:22:15 giờ Việt Nam. Mỗi lượt có 12 ca, 0 thất bại do so sánh, 1 lỗi thực thi, 0 bỏ qua. Maven báo `BUILD FAILURE`. |
| Bộ kiểm thử `0504662` | 12/12 ca tích hợp đạt khi có sẵn dữ liệu mẫu. Hai lượt tiếp theo kết thúc lúc 21:45:15 và 21:45:40 đều đạt 127 ca đơn vị và 12 ca tích hợp. |
| Tài liệu nhóm tại `fbe6e11` | Dùng [kịch bản](https://github.com/ManhCR7J97Vrus/CNPMproject/blob/fbe6e115637484cd73243d8db853c26c07676c9b/docs/test/mysql-workflows/test-scenarios.md), [sổ lỗi](https://github.com/ManhCR7J97Vrus/CNPMproject/blob/fbe6e115637484cd73243d8db853c26c07676c9b/docs/test/mysql-workflows/defect-log.md) và [checklist hồi quy](https://github.com/ManhCR7J97Vrus/CNPMproject/blob/fbe6e115637484cd73243d8db853c26c07676c9b/docs/test/mysql-workflows/regression-checklist.md) để tra mã. Chưa kiểm thử ứng dụng tại SHA này. |
| Excel nhóm | Đối chiếu cột E–J của trang `Ma trận TC` trong `02_DanhSach_ChucNang_Va_Test.xlsx`. Mã TC chỉ tình huống liên quan. Điều kiện và bước trong Excel có thể rộng hơn phép thử API. |

## Kết quả theo kịch bản

Mỗi dòng là một phương thức tại `0504662`. Một mã KT có thể gồm nhiều phương thức. Cột kết quả chỉ áp dụng cho phần mô tả trong cùng dòng.

| Ca | Kịch bản | TC liên quan | Phép kiểm và kết quả quan sát | 0504662 |
|---|---|---|---|---|
| 01 | KT-03 | TC-01.1.2.1a | Khóa nhân viên. Đăng nhập lại và dùng token cũ đều nhận 401. Khách truy cập phiếu nhập nhận 403. | Đạt |
| 02 | KT-04 | TC-02.1.1.2a, TC-02.3.2.1a | SKU trùng nhận 409. Ngừng nhà cung cấp chặn phiếu mới, phiếu cũ vẫn tham chiếu đúng nhà cung cấp. | Đạt |
| 03 | KT-11 | TC-03.1.2.2a | Tồn 10, xác nhận nhập 50 rồi gửi lại. Lần hai nhận 409, tồn 60, chỉ có một bút toán nhập. | Đạt |
| 04 | KT-10 | TC-03.1.2.3a | Khóa ô B trước khi xác nhận phiếu hai dòng. API trả 422, hai ô vẫn có 6 và 8, không có bút toán, phiếu ở `RECEIVED`. | Đạt |
| 05 | KT-18 | TC-05.2.2.1a, TC-05.2.2.2a | Đề xuất 15 đơn vị theo hạn dùng chia 8 và 7. Không giữ hàng khi xem trước. SKU không hạn ưu tiên lô nhập trước. | Đạt |
| 06 | KT-20 | TC-05.3.1.2b | Hai yêu cầu duyệt song song, mỗi đơn 8 trên tồn 10. Một yêu cầu trả 200, một trả 409. Giữ 8, hủy đơn trước khi lấy thì giữ về 0. | Đạt |
| 07 | KT-27 | TC-06.1.2.1a, TC-07.3.2.1a | Lấy nhiều lần, đóng gói, phân công và bàn giao 15 từ hai ô có 8 và 10. Bàn giao lặp nhận 409. Tổng tồn còn 3, không còn giữ. | Đạt |
| 08 | KT-27 | TC-07.2.1.1a | Từ chối nhân viên phân công chuyến, người nhận sai vai trò, chuyến đang hoạt động bị tạo trùng và mã vận đơn trùng. | Đạt |
| 09 | KT-16 | TC-09.2.1.1b, TC-09.2.2.2a | Báo cáo ngày có đầu kỳ 20, nhập 2, chuyển nội bộ ròng 0, cuối kỳ 22. Nhân viên xem báo cáo hoặc truy vết lô nhận 403. | Đạt |
| 10 | KT-27 | TC-10.1.1.2a, TC-10.1.2.1a | Khách thứ hai không thấy đơn của khách thứ nhất khi lọc và nhận 404 khi mở trực tiếp. | Đạt |
| 11 | KT-11 | TC-03.1.1.2a, TC-03.2.2.2b, TC-03.2.2.2c | Từ chối lượng lẻ, thiếu lô, thiếu hạn hoặc hạn trước ngày sản xuất. Đặt 50, nhận 48 hàng hỏng, thiếu 2, đạt 0. | Đạt |
| 12 | KT-23 | TC-05.3.2.1b | Hủy trực tiếp đơn đã đóng gói. Kiểm tra đúng ràng buộc chặn hủy và xác minh đơn, tồn, bút toán đều giữ nguyên. | Đạt |

**Giới hạn phạm vi.** KT-03 chưa kiểm tra quyền sở hữu theo nhà cung cấp. KT-10 và KT-11 dùng một bước xác nhận ghi sổ. KT-20 dùng hai yêu cầu đồng thời của cùng tài khoản quản lý. KT-27 chưa kiểm tra trùng lịch xe, giới hạn hãng vận tải, hẹn lại hoặc hoàn hàng. Không dùng kết quả này để đánh dấu toàn bộ TC, UI hay E2E đã đạt.

## KT-23 · Hủy đơn sau khi đóng gói

**Quy tắc đã xác nhận** là giữ nguyên đơn và phần giữ chỗ khi quản lý yêu cầu hủy trực tiếp mà hàng chưa được trả về ô. Ca Excel `TC-05.3.2.1b` ở dòng 61 dùng 5 hộp. Lượt API dùng 8 đơn vị trên tồn 10. Cần phân biệt ba bước khi ghi kết quả.

| Bước kiểm tra | Mong đợi | Thực tế lần cuối | Đánh giá |
|---|---|---|---|
| 1. Quản lý yêu cầu hủy đơn `PACKED` trước khi trả hàng | Yêu cầu trả hàng và bảo toàn số giữ | Đơn 31 vẫn `PACKED`, tồn 10, đã lấy 8, giữ 8. Không lưu lý do hủy. MockMvc nhận ngoại lệ khi MySQL chặn cập nhật. | Số dư đúng. Chưa xác nhận thông báo yêu cầu trả hàng. |
| 2. Nhân viên xác nhận trả đủ về ô ban đầu | Có xác nhận trả đủ làm căn cứ duyệt lại | Ca dừng ở bước 1 | Chưa chạy |
| 3. Quản lý duyệt hủy lại sau khi trả đủ | Đơn chuyển sang đã hủy, giải phóng đúng phần giữ, tồn thực không đổi | Chưa đến bước này | Chưa chạy |

**KT-23 đạt trong phạm vi kiểm tra hoàn tác.** Bản tạm kỳ vọng HTTP 200 và hủy ngay nên từng báo lỗi. Ở `0504662`, `pickedCancellationCannotConsumeReservedStock` kiểm tra đúng ngoại lệ từ [hàm hủy](../../../warehouse/src/main/java/com/warehouse/service/impl/OutboundOrderServiceImpl.java). Khi số đã lấy là 8, việc đặt số giữ về 0 vi phạm `ck_outitem_qty`. Test kiểm tra nguyên nhân gốc và đối chiếu lại cả đơn hàng, số dư và lịch sử biến động. Chưa xác nhận được mã HTTP từ chối có kiểm soát hoặc toàn bộ luồng `TC-05.3.2.1b`.

**Ca đối chứng.** Đơn khác giữ 8 nhưng chưa lấy hàng. Quản lý hủy thành công, trạng thái `CANCELLED`, tồn 10, giữ 0. Sau bàn giao, yêu cầu hủy trong ca 07 nhận 409.

## Theo dõi lỗi và hồi quy

| Mục | Cập nhật từ lượt kiểm tra | Khi kiểm tra lại |
|---|---|---|
| BUG-01 | Bộ mới tạo nhà cung cấp riêng, tra theo giấy phép và kiểm tra mã `SUP-<id>`. Không gọi `cancel-request`. | Ghi riêng các chức năng còn thiếu. |
| BUG-02 | Profile `dev` nạp được ứng dụng. Lượt này không thử lại profile mặc định. | Ghi rõ profile và SHA trong báo cáo. |
| BUG-03 | Bản mới tạo tài khoản riêng mỗi lượt. Không còn lỗi 401 khi chạy với dữ liệu mẫu có sẵn `admin`. | Kiểm tra lại nếu thay đổi cách khởi tạo tài khoản. |
| R-02, R-03 | `0504662` chạy đủ 12 ca tích hợp. [Báo cáo gốc](https://github.com/ManhCR7J97Vrus/CNPMproject/blob/fbe6e115637484cd73243d8db853c26c07676c9b/docs/test/mysql-workflows/execution-report.md) vẫn phản ánh các lượt chạy bộ Java trong repo. | Khi đổi SHA ứng dụng, chạy lại và ghi riêng số ca bị bỏ qua. |
| R-07, R-09, KT-23 | Có kết quả API cho hủy trước lấy hàng, bàn giao lặp và hủy sau đóng gói. | Kiểm tra riêng từng trạng thái, thông báo từ chối, số dư từng ô và số bút toán. Đối chiếu đủ ba bước KT-23. |
