# SPRINT REVIEW – ĐÁNH GIÁ TIẾN ĐỘ DỰ ÁN

**Phiên bản tham chiếu:** `bbb37510be26d657006dc78237d41dad9b014672`

**Trạng thái:** Dự thảo, chờ xác nhận của nhóm.

## 1. Mục đích

Rà soát kết quả hiện có theo ba Sprint, kiểm thử và các vấn đề còn tồn tại. Không thay thế biên bản Sprint Review lịch sử.

## 2. Sprint 1

Mục tiêu: nền tảng, xác thực, danh mục, vị trí và nhập kho. Có API quản trị và nhập, tồn; unit test liên quan đạt theo SHA 79b6300. Chưa đủ bằng chứng E2E nhập, đồng thời và UI. 9 Must; 8 Một phần, 1 Bị chặn.

## 3. Sprint 2

Mục tiêu: đơn, phân bổ, giữ chỗ, lấy/đóng gói và giao nhận. Có API chính và unit test; US14 thiếu bằng chứng, ngoại lệ giao nhận và hủy sau khi lấy chưa xác minh đầy đủ. 7 Must, 2 Should; 8 Một phần, 1 Chờ xác minh.

## 4. Sprint 3

Mục tiêu: kiểm kê, điều chỉnh, điều chuyển, báo cáo và nghiệm thu. Có API điều chuyển, cảnh báo, báo cáo, truy vết. US19–20 chỉ thiết kế, chưa có hai bảng và backend tại mốc này; UI mô phỏng không phải nghiệm thu. 8 Must, 1 Should; 5 Một phần, 4 Bị chặn.

## 5. Kết quả kiểm thử và triển khai tại mốc rà soát

| Hạng mục | Kết quả |
|---|---|
| Unit test | 127/127 đạt tại 79b6300 |
| Integration gốc | 0/12 vào thân phương thức, bị chặn bước chuẩn bị |
| UI | 16 ca chưa có kết quả trong báo cáo gốc |
| E2E | 5 bước chưa chạy |
| JAR, sao lưu/khôi phục | RUN và BK có kết quả theo biên bản 79b6300 |
| Docker sạch, demo ngoài | Chưa xác nhận trong báo cáo gốc |

## 6. Minh chứng bổ sung sau mốc rà soát (không gộp kết quả)

- [Cài mới Compose tại 43a1bc4](https://github.com/ManhCR7J97Vrus/CNPMproject/blob/55430c0e7fe399c7a88bcd2c2dfa75385df0f839/docs/deploy/phuong/fresh-install-evidence.md): volume mới, health UP, 5 vai trò đăng nhập, tồn 2.894 và giữ 270; chưa thử sao lưu/khôi phục trong lượt này. So sánh 43a1bc4 với 79b6300 chỉ có thay đổi tài liệu.
- [Kiểm thử lại](https://github.com/ManhCR7J97Vrus/CNPMproject/blob/fa634c8b503d4b942127db40214b7a66094c756d/docs/test/mysql-workflows/retest-79b6300.md): ứng dụng 79b6300 với bộ test tạm sửa ngoài repo chạy đủ 12 ca, 11 đạt và 1 ngoại lệ KT-23; Maven BUILD FAILURE. Bộ gốc vẫn 0/12. Không thay kết quả gốc hoặc đánh dấu toàn bộ UI/E2E/TC đạt.
- Không dùng backend kiểm kê bổ sung sau bbb37510 hoặc kết quả 152 unit của bản mới để nghiệm thu mốc cũ.

## 7. Thống kê tiến độ

| Sprint | Tổng | Must | Should | Đạt | Một phần | Bị chặn | Chờ xác minh |
|---|---:|---:|---:|---:|---:|---:|---:|
| Sprint 1 | 9 | 9 | 0 | 0 | 8 | 1 | 0 |
| Sprint 2 | 9 | 7 | 2 | 0 | 8 | 0 | 1 |
| Sprint 3 | 9 | 8 | 1 | 0 | 5 | 4 | 0 |
| Tổng | 27 | 24 | 3 | 0 | 21 | 5 | 1 |

27/27 đã lập dòng truy vết; 21/27 có bằng chứng một phần. Số 0 thể hiện chưa có xác nhận đầy đủ, không có nghĩa phần mềm không hoạt động. Tỷ lệ Sprint = số US đáp ứng mọi tiêu chí / số US cam kết × 100%. Chưa xác minh cam kết lịch sử và nghiệm thu thực tế nên không công bố tỷ lệ hoàn thành thực tế.

## 8. Vấn đề và bước tiếp theo

| Mã | Vấn đề | Phụ trách | Điều kiện đóng |
|---|---|---|---|
| BUG-01 | Sai khác test/API và tài khoản, đã có một phần bằng chứng | Việt Anh và chủ API | Kiểm thử lại bộ gốc |
| BUG-02 | Flyway, profile dev vượt bước context | Việt Anh, Hồng Anh | Xác nhận cấu hình test |
| BUG-03 | admin trong dump trả 401 | Việt Anh | Chạy lại bộ gốc |
| GAP-01 | Bàn giao lặp | Hoàng, Hào | Bản tạm có ca đạt; xác nhận bộ chính |
| GAP-02 | Duyệt đồng thời | Việt Anh | Bản tạm có ca đạt; xác nhận bộ chính |
| GAP-03 | Xác nhận nhập đồng thời | Việt Anh | Có kiểm thử thật |
| GAP-04 | Điều chuyển và đối soát | Thành | Có kết quả bản chốt |
| GAP-05 | Thiếu kiểm kê/điều chỉnh tại mốc | Mạnh, Thành | API, schema, UI và MySQL |
| GAP-06 | Truy vết Excel SRS | Phương, Việt Anh | Bổ sung toàn bộ TC; báo cáo retest mới chỉ liên kết TC liên quan |
| KT-23 | Hủy PACKED: rollback, giữ nguyên số dư; test tạm gặp ngoại lệ, chưa hoàn tất trả hàng/hủy lại | Hoàng, Hào, Việt Anh | Đủ 3 bước, thông báo và đối soát |

Ưu tiên P0: US19–20, tích hợp bộ chính, chốt SHA. P1: E2E, UI, đồng thời, ngoại lệ và demo. P2: xác minh Should và hồ sơ. Đây là mức xử lý đề xuất, không đổi Must/Should.

## 9. Thống kê trách nhiệm

| Người | US | Sản phẩm |
|---|---|---|
| Nguyễn Hữu Phương | US01,27 | Hồ sơ Agile và nghiệm thu |
| Nguyễn Hồng Anh | US03,26 | Triển khai, sao lưu, sơ đồ |
| Nguyễn Hải Đăng | US02,04,05 | Phân quyền, wireframe, UI |
| Nguyễn Việt Anh | US07–09,25 | Kiểm thử và báo cáo |
| Nguyễn Duy Hoàng | US10–15 | Xuất kho, Observer, Sequence |
| Chu Văn Hào | US16–18 | Giao nhận, Activity, slide/video |
| Kiều Tiến Mạnh | US19–20 | Kiểm kê và Class Diagram |
| Nguyễn Xuân Thành | US06,21–24; phối hợp US19–20 | ERD, SQL/UI, đối soát |

Phân công không phải phần trăm đóng góp; chưa xác minh toàn bộ lịch sử commit/PR.

## 10. Kết luận

Chưa đủ điều kiện nghiệm thu MVP. Giữ US19–20 Must; nếu đổi phạm vi, ghi lý do, người phê duyệt và ngày. Nguồn chi tiết: [ma trận truy vết](../traceability.md).

Người tổng hợp: Nguyễn Hữu Phương. Kiểm tra chéo: Kiều Tiến Mạnh. Ngày họp, thành viên tham dự và quyết định nhóm: chưa xác nhận.
