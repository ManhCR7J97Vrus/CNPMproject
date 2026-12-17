# REQUIREMENTS TRACEABILITY MATRIX

**Phiên bản rà soát:** `bbb37510be26d657006dc78237d41dad9b014672`

**Người phụ trách:** Nguyễn Hữu Phương. **Trạng thái:** Dự thảo, chờ xác nhận chéo.

## 1. Mục đích và quy ước

Truy vết đủ 27 US, 24 Must và 3 Should. Đạt: đủ toàn bộ tiêu chí và bằng chứng; Một phần: có triển khai/minh chứng một phần; Bị chặn: chưa thể nghiệm thu; Chờ xác minh: chưa đủ cơ sở. Đường dẫn API có tiền tố /api/v1. Liên kết lại KT/UI theo nội dung và US gốc là đề xuất, cần Việt Anh/Đăng xác nhận.

## 2. Bằng chứng

| Mã | Nguồn |
|---|---|
| E01 | [Test Scenarios](https://github.com/ManhCR7J97Vrus/CNPMproject/blob/bbb37510be26d657006dc78237d41dad9b014672/docs/test/mysql-workflows/test-scenarios.md) |
| E02 | [Execution Report](https://github.com/ManhCR7J97Vrus/CNPMproject/blob/bbb37510be26d657006dc78237d41dad9b014672/docs/test/mysql-workflows/execution-report.md) |
| E03 | [Defect Log](https://github.com/ManhCR7J97Vrus/CNPMproject/blob/bbb37510be26d657006dc78237d41dad9b014672/docs/test/mysql-workflows/defect-log.md) |
| E04 | [UI Test Cases](https://github.com/ManhCR7J97Vrus/CNPMproject/blob/bbb37510be26d657006dc78237d41dad9b014672/docs/test/ui/cases.md) |
| E05 | [Role Matrix](https://github.com/ManhCR7J97Vrus/CNPMproject/blob/bbb37510be26d657006dc78237d41dad9b014672/docs/ui/role-matrix.md) |
| E06 | [Database Verification](https://github.com/ManhCR7J97Vrus/CNPMproject/blob/bbb37510be26d657006dc78237d41dad9b014672/docs/database/verification.md) |
| E07 | [Deployment Verification](https://github.com/ManhCR7J97Vrus/CNPMproject/blob/bbb37510be26d657006dc78237d41dad9b014672/docs/deploy/verification.md) |
| E08 | [Database Design](https://github.com/ManhCR7J97Vrus/CNPMproject/blob/bbb37510be26d657006dc78237d41dad9b014672/docs/database/README.md) |
| E09 | [README](https://github.com/ManhCR7J97Vrus/CNPMproject/blob/bbb37510be26d657006dc78237d41dad9b014672/README.md) |
| E10 | [Stocktake API Design](https://github.com/ManhCR7J97Vrus/CNPMproject/blob/bbb37510be26d657006dc78237d41dad9b014672/docs/database/stocktake-api.md) |
| E11 | [Schema SQL](https://github.com/ManhCR7J97Vrus/CNPMproject/blob/bbb37510be26d657006dc78237d41dad9b014672/backupdata.sql) |
| E12 | [Fresh install evidence](https://github.com/ManhCR7J97Vrus/CNPMproject/blob/55430c0e7fe399c7a88bcd2c2dfa75385df0f839/docs/deploy/phuong/fresh-install-evidence.md) |
| E13 | [Retest 79b6300](https://github.com/ManhCR7J97Vrus/CNPMproject/blob/fa634c8b503d4b942127db40214b7a66094c756d/docs/test/mysql-workflows/retest-79b6300.md) |
| E14 | [InboundOrderController](https://github.com/ManhCR7J97Vrus/CNPMproject/blob/bbb37510be26d657006dc78237d41dad9b014672/warehouse/src/main/java/com/warehouse/controller/InboundOrderController.java) |

## 3. Mốc phiên bản

| Mốc | Ý nghĩa |
|---|---|
| V01 | bbb37510be26d657006dc78237d41dad9b014672 – mã và tài liệu rà soát |
| V02 | 79b6300cd0f8acbf2d8a326b35639847e0b4a669 – phiên bản thực thi 127 unit và báo cáo triển khai |
| V03 | 8662d2c kèm thay đổi cục bộ chưa commit – bản thử riêng của Thành |
| V04 | Hồ sơ Agile dự thảo trên nhánh docs/backlog-traceability |
| V05 | 43a1bc4 – thử cài mới Compose, báo cáo E12 commit sau |
| V06 | 79b6300 với bộ test tạm điều chỉnh ngoài repo, báo cáo E13 commit sau |

V05/V06 là minh chứng hồi cứu bổ sung, không dùng kết quả backend kiểm kê của main mới hơn cho V01. Không gộp số test giữa phiên bản.

## 4. Sprint 1

| US | Tiêu chí chấp nhận tóm tắt | API/UI/tài liệu | Mã kiểm thử | Kết quả và bằng chứng tại mốc gốc | Phiên bản | Trạng thái |
|---|---|---|---|---|---|---|
| US01 | Hồ sơ MVP, thiết kế, quy tắc nhất quán | docs/agile/; docs/database/ | Review tài liệu | Đã soạn hồ sơ, chờ xác nhận; E08,E11 | V01,V04 | Một phần |
| US02 | Đăng nhập hợp lệ, khóa tài khoản, phân quyền | /auth/login; /users; /users/me | KT-01–03; UI-01–06,13 | Unit và một số HTTP đạt; IT gốc/UI chưa hoàn tất; E01–05,E07 | V01,V02 | Một phần |
| US03 | Repo, schema và bản chạy tái lập | README; compose.yaml; backupdata.sql | RUN01–05; CFG01–05 | Build/JAR đạt theo V02; Docker sạch ở báo cáo gốc chưa xác minh; E07,E09 | V02 | Một phần |
| US04 | Quản lý SKU/danh mục/NCC, không trùng mã | /products; /suppliers | KT-04; UI-07–08 | Unit đạt; IT/UI gốc chưa hoàn tất; E01–04 | V01,V02 | Một phần |
| US05 | Vị trí hợp lệ, khóa ô, bảo quản | /locations | KT-05–06,10; UI-09 | Unit đạt; IT/UI chưa hoàn tất; E01–04 | V01,V02 | Một phần |
| US06 | Tồn đúng theo SKU,lô,ô | /inventory; /inventory/summary; /batches | KT-12 | Unit và một số đối chiếu HTTP đạt; E01,E02,E07; thử lọc riêng E06 | V01,V02,V03 | Một phần |
| US07 | Lập phiếu, ghi thực nhận và tình trạng | /inbound-orders; /inbound-orders/{id}/receive | KT-07–08; UI-10–11 | Unit đạt; thiếu UI/E2E; E01,E02,E04 | V01,V02 | Một phần |
| US08 | Xác nhận nhập đúng một lần, ghi IN | /inbound-orders/{id}/confirm; /movements | KT-09–11; UI-11; KT-30 bước 1 | Unit xác nhận lặp đạt; thiếu IT gốc và ảnh đối soát; E01–04,E14 | V01,V02 | Một phần |
| US09 | Kiểm thử/demo trọn luồng nhập | API nhập, tồn, lịch sử | KT-07–12; KT-30 bước 1 | E2E chưa chạy theo báo cáo gốc; E01–03 | V02 | Bị chặn |

## 5. Sprint 2

| US | Tiêu chí chấp nhận tóm tắt | API/UI/tài liệu | Mã kiểm thử | Kết quả và bằng chứng tại mốc gốc | Phiên bản | Trạng thái |
|---|---|---|---|---|---|---|
| US10 | Khách tạo và chỉ xem đơn mình | /outbound-orders | KT-17; UI-12–13 | Unit, một số HTTP đạt; E01,E02,E04,E07 | V01,V02 | Một phần |
| US11 | Duyệt giữ đúng lượng, không giữ vượt/trùng | /outbound-orders/{id}/approve | KT-19–20; KT-30 bước 2 | Unit đạt; IT đồng thời gốc chưa chạy; E01–03 | V01,V02 | Một phần |
| US12 | Không cấp phát lô hết hạn/hỏng | /outbound-orders/{id}/suggestions; /outbound-orders/{id}/approve | KT-12,18 | Unit liên quan đạt; cần xác minh khi xuất; E01–03 | V01,V02 | Một phần |
| US13 | Gợi ý đúng FEFO/FIFO | /outbound-orders/{id}/suggestions | KT-18 | Unit đạt; IT gốc chưa thực thi; E01–03 | V01,V02 | Một phần |
| US14 | Hàng chờ theo hạn giao/dịch vụ | /outbound-orders; priority; delivery_deadline | Chưa có ca riêng xác định | Có dữ liệu hỗ trợ, chưa xác minh chính sách hàng chờ; E11 | V01 | Chờ xác minh |
| US15 | Lấy/đóng gói đúng số lượng | /outbound-orders/{id}/pick; /outbound-orders/{id}/pack | KT-22; KT-30 bước 4 | Unit đạt; E2E chưa chạy; E01,E02 | V01,V02 | Một phần |
| US16 | Phân công hợp lệ, tài xế chỉ xem chuyến mình | /shipments; /shipments/drivers; /shipments/mine | KT-24–25,27; UI-14 | Unit, đọc chuyến HTTP đạt; E01–04,E07 | V01,V02 | Một phần |
| US17 | Bàn giao giảm tồn và ghi OUT một lần | /outbound-orders/{id}/handover; /movements | KT-26–27; KT-30 bước 4 | Unit bàn giao đạt; thiếu ca lặp trong bộ gốc GAP-01; E01–03 | V01,V02 | Một phần |
| US18 | Hủy hợp lệ, trả giữ, nhận trễ/không nhận | /outbound-orders/{id}/cancel; /shipments | KT-21,23,27; KT-30 bước 3 | Unit hủy đạt; chưa đủ ngoại lệ; E01–03 | V01,V02 | Một phần |

## 6. Sprint 3

| US | Tiêu chí chấp nhận tóm tắt | API/UI/tài liệu | Mã kiểm thử | Kết quả và bằng chứng tại mốc gốc | Phiên bản | Trạng thái |
|---|---|---|---|---|---|---|
| US19 | Lập phiếu, chốt số, đếm và bảo vệ tồn | stocktakes, stocktake_lines; API /stocktakes đề xuất | KT-28; UI-16; KT-30 bước 5 | Chưa có API/schema; UI mô phỏng ở V03; E03,E04,E06,E08,E10,E11 | V01,V03 | Bị chặn |
| US20 | Duyệt điều chỉnh đúng quyền, lý do, xử lý hàng hỏng | inventory_movements; API /stocktakes/{id}/approve đề xuất | KT-29; KT-30 bước 5 | Thiếu luồng đầy đủ và test server; E03,E06,E10 | V01,V03 | Bị chặn |
| US21 | Điều chuyển hợp lệ, bảo toàn tổng tồn | /movements/transfer | KT-13,16 | Unit đạt; đối soát chuyển thật trên bản cục bộ; E01,E02,E06 | V01,V02,V03 | Một phần |
| US22 | Cảnh báo đúng ngưỡng/hạn | /alerts/low-stock; /alerts/expiring; /batches/alerts | KT-14 | Unit đạt; đối soát SQL bản cục bộ; E01,E02,E06 | V01,V02,V03 | Một phần |
| US23 | Dashboard, báo cáo nhất quán | /dashboard/summary; /reports/stock-summary | KT-15–16; UI-15 | Unit, JSON trên bản triển khai; CSV thử cục bộ; E01,E02,E06,E07 | V01,V02,V03 | Một phần |
| US24 | Truy vết lô/chứng từ/người thao tác | /batches/{id}/trace; /movements | KT-15–16 | Có API, thử cục bộ; IT gốc chưa hoàn tất; E01,E02,E06 | V01,V02,V03 | Một phần |
| US25 | Kiểm thử tích hợp, quyền, đồng thời | docs/test/mysql-workflows/; docs/test/ui/ | KT-01–30; UI-01–16 | 127 unit đạt; 12 IT gốc chưa vào thân ca; UI/E2E chưa hoàn tất; E01–04 | V02 | Bị chặn |
| US26 | Triển khai, sao lưu, khôi phục | docs/deploy/; README | RUN01–05; BK01–03 | JAR và backup/restore đạt V02; Docker sạch/demo ngoài chưa xác minh tại báo cáo gốc; E07,E09 | V02 | Một phần |
| US27 | Hồ sơ, demo, nghiệm thu đúng bản chốt | docs/agile/; docs/traceability.md | Review; KT-30 | Dự thảo, thiếu nghiệm thu và xác nhận; E02,E03 | V01,V04 | Bị chặn |

## 7. Bổ sung minh chứng sau mốc rà soát

| US liên quan | Kết quả bổ sung | Mốc |
|---|---|---|
| US02, US04 | KT-03, KT-04 đạt trên bộ tạm; TC-01.1.2.1a, TC-02.1.1.2a, TC-02.3.2.1a liên quan | E13,V06 |
| US03, US06, US26 | Compose cài mới, health UP, 5 vai trò đăng nhập, tồn 2.894, giữ 270; chưa thử backup/restore lần này | E12,V05 |
| US05, US07, US08, US09 | KT-10, KT-11 đạt trên bộ tạm; nhập 50 từ tồn 10, lặp nhận 409, tồn 60, một IN. TC-03.1.2.2a và các TC liên quan trong E13; chưa có E2E toàn luồng | E13,V06 |
| US11–13 | KT-18 và KT-20 đạt trên bộ tạm; FEFO/FIFO và duyệt đồng thời | E13,V06 |
| US10, US15–18 | Một số KT-27 đạt, kể cả bàn giao lặp; KT-23 hủy PACKED gặp ngoại lệ, rollback giữ số dư; trả hàng và duyệt hủy lại chưa chạy | E13,V06 |
| US21, US23, US24 | KT-16 trên bộ tạm: chuyển nội bộ ròng 0, báo cáo đúng, STAFF bị từ chối báo cáo/truy vết | E13,V06 |
| US25 | 12 ca bản tạm chạy đủ, 11 đạt, 1 ngoại lệ, BUILD FAILURE. Bộ Java gốc vẫn 0/12 vào thân phương thức | E13,V06 |

Không coi toàn bộ các TC liên quan hoặc UI/E2E đã đạt. Cần kiểm chứng bằng chứng và xác nhận chéo trước khi đổi trạng thái.

## 8. Phân công

| US | Phụ trách | Kiểm tra chéo |
|---|---|---|
| US01,27 | Nguyễn Hữu Phương | Kiều Tiến Mạnh |
| US03,26 | Nguyễn Hồng Anh | Nguyễn Xuân Thành |
| US02,04,05 | Nguyễn Hải Đăng | Chu Văn Hào |
| US07–09,25 | Nguyễn Việt Anh | Nguyễn Hải Đăng |
| US10–15 | Nguyễn Duy Hoàng | Nguyễn Việt Anh |
| US16–18 | Chu Văn Hào | Nguyễn Hữu Phương |
| US19–20 | Kiều Tiến Mạnh | Nguyễn Duy Hoàng |
| US06,21–24 | Nguyễn Xuân Thành | Nguyễn Hồng Anh |

Thành phối hợp Mạnh về SQL/UI kiểm kê.

## 9. Truy vết US08

BR10–12 → [Controller xác nhận nhập](https://github.com/ManhCR7J97Vrus/CNPMproject/blob/bbb37510be26d657006dc78237d41dad9b014672/warehouse/src/main/java/com/warehouse/controller/InboundOrderController.java) → KT-09 (confirmPostsStock, confirmTwice, confirmBeforeReceiving; unit đạt ở V02) → KT-11 (IT gốc chưa chạy; bản tạm E13 có kết quả xác nhận lặp 409, tồn 10+50=60, một IN) → UI-11 và KT-30 bước 1 chưa hoàn thành. Thiếu ảnh/log đối soát được kiểm chứng và xác nhận chéo; trạng thái Một phần. Không tạo ảnh giả.

## 10. Tổng hợp và tồn đọng

| Sprint | Tổng | Đạt | Một phần | Bị chặn | Chờ xác minh |
|---|---:|---:|---:|---:|---:|
| Sprint 1 | 9 | 0 | 8 | 1 | 0 |
| Sprint 2 | 9 | 0 | 8 | 0 | 1 |
| Sprint 3 | 9 | 0 | 5 | 4 | 0 |
| Tổng | 27 | 0 | 21 | 5 | 1 |

Đã lập dòng truy vết 27/27. Số 0 tại Đạt chỉ là chưa có xác nhận đầy đủ. Chưa tính tỷ lệ nghiệm thu thực tế. Các lỗi BUG-01–03, GAP-01–06, KT-23 và US19–20 được quản lý trong [Sprint Review](agile/sprint-review.md). Chưa có toàn bộ Excel SRS để đối chiếu TC; E13 chỉ liên kết một phần.

## 11. Cập nhật nghiệm thu

Mỗi thành viên gửi: Mã US / Tiêu chí / Việc đã làm / API/UI hoặc tài liệu / Mã test / Kết quả / Link bằng chứng / SHA/PR / Người kiểm tra / Việc còn thiếu.

Chỉ chuyển Đạt khi toàn bộ tiêu chí được xác minh. US19–20 giữ Must; thay đổi phạm vi cần phê duyệt, ngày và lý do. US27 chưa nghiệm thu.
