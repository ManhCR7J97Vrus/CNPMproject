# Kịch bản kiểm thử gắn với US và test cụ thể

Người phụ trách: Nguyễn Việt Anh.

"Đạt (unit)" nghĩa là test dùng mock đã đạt, chưa phải kiểm chứng trên MySQL.
Viết tắt: UT** = unit (mock), IT = tích hợp MySQL (`WarehouseWorkflowTest`), E2E = kịch bản đầu-cuối ở mục 3.

## 1. Bảng kịch bản

| Mã | US dự kiến | Kịch bản | Loại | Test hiện có | Trạng thái |
|---|---|---|---|---|---|
| KT-01 | US02 | Đăng nhập đúng/sai/tài khoản khóa/mật khẩu quá 72 byte; token đổi vai trò hoặc khóa thì mất hiệu lực | UT | `AuthServiceTest` (6), `JwtServiceTest` (6) | Đạt (unit, `79b6300`) |
| KT-02 | US02 | Quản trị tài khoản: trùng tên, tự khóa/tự hạ quyền/tự xóa, xóa quản trị cuối | UT | `UserServiceTest` (14) | Đạt (unit, `79b6300`) |
| KT-03 | US02 | Tài khoản bị khóa mất phiên; API từ chối sai vai trò | IT | `accountsLockAndSupplierOwnership` | Chưa chạy được: context lỗi Flyway (BUG-02) |
| KT-04 | US05 | Danh mục SKU/nhà cung cấp: chuẩn hóa mã, trùng SKU, tồn tối thiểu âm hoặc lẻ, ẩn hàng ngừng bán; NCC ngừng hoạt động không làm mất phiếu cũ | UT + IT | `ProductServiceTest` (8), `SupplierServiceTest` (5); IT `catalogValidationAndInactiveSupplierPreserveExistingDocument` | UT đạt (`79b6300`); IT chưa chạy được: `@BeforeAll` đăng nhập `admin` 401 (BUG-03) |
| KT-05 | US05 | Vị trí kho: trùng mã, khóa ô có tồn, đổi điều kiện ô có tồn, gợi ý ô phù hợp | UT | `LocationServiceTest` (9) | Đạt (unit, `79b6300`) |
| KT-06 | US05 | Hàm kiểm tra giá trị: số lượng dương, mã chứng từ, trạng thái | UT | `WarehouseRulesTest` (7) | Đạt (unit, `79b6300`) |
| KT-07 | US07–US08 | Nhập kho: tạo phiếu, nhà cung cấp/SKU không hợp lệ, số lượng 0 hoặc lẻ, ngày dự kiến trong quá khứ | UT | `InboundOrderServiceTest`: `createDraft`, `inactiveSupplier`, `inactiveProduct`, `fractionalQuantity`, `zeroQuantity`, `rejectPastExpectedDate`, `rejectSkuOutsideSupplierCatalog`, `searchReferenceMatchesPartIgnoringCase` (8) | Đạt (unit, `79b6300`) |
| KT-08 | US08 | Nhận hàng: đủ, thiếu, hỏng; thiếu mã lô/hạn dùng; hạn trước ngày sản xuất; phải nhận mọi dòng | UT | `receiveFullQuantity`, `receiveShortage`, `receiveDamaged`, `missingBatchNo`, `missingExpiry`, `expiryBeforeManufacture`, `mustReceiveEveryLine`, `rejectExpiredGoodAtReceiptAndConfirmation` (8) | Đạt (unit, `79b6300`) |
| KT-09 | US08 | Xác nhận nhập ghi tồn đúng một lần; xác nhận lặp không tăng tồn; xác nhận trước khi nhận bị từ chối | UT | `confirmPostsStock`, `confirmTwice`, `confirmBeforeReceiving` (3) | Đạt (unit, `79b6300`) |
| KT-10 | US08 | Ô khóa hoặc sai điều kiện bảo quản chặn nhập (cả phiếu, không ghi dở) | UT + IT | `wrongStorageCondition`, `lockedLocation`; IT `laterLockedLocationStopsEveryInboundLine` | UT đạt (`79b6300`); IT chưa chạy được: `@BeforeAll` đăng nhập `admin` 401 (BUG-03) |
| KT-11 | US08 | Nhập trên MySQL: lặp xác nhận chỉ một bút toán IN; số nhận/số đạt/lô/hạn kiểm tra trước khi xác nhận | IT | `approvalDoesNotPostAndReplaysDoNotCreateStock`, `receivingValidatesPhysicalCountsExpiryAndLotBeforeConfirmation` | Chưa chạy được: context lỗi Flyway (BUG-02) |
| KT-12 | US09 | Tồn khả dụng = thực − giữ; lô hết hạn, lô hỏng không khả dụng; ẩn dòng 0; lọc | UT | `InventoryServiceTest` (6) | Đạt (unit, `79b6300`) |
| KT-13 | US09 | Chuyển ô: nguồn giảm, đích tăng, ghi `TRANSFER`; quá khả dụng, trùng ô, ô khóa, sai điều kiện, số lẻ bị từ chối | UT | `StockTransferTest` (6) | Đạt (unit, `79b6300`) |
| KT-14 | US09 | Cảnh báo tồn thấp, cận hạn, hết hạn nhất quán | UT | `StockAlertTest` (6) | Đạt (unit, `79b6300`) |
| KT-15 | US23–US24 | Báo cáo kỳ: đầu kỳ + nhập − xuất ± điều chỉnh = cuối kỳ; giữ chỗ không đổi tồn đầu; từ ngày sau đến ngày bị từ chối | UT | `ReportServiceTest` (5) | Đạt (unit, `79b6300`) |
| KT-16 | US23–US24 | Báo cáo trên MySQL: gồm trọn ngày làm việc; chuyển ô cùng kho cộng ra 0; staff bị chặn báo cáo/truy vết lô | IT | `reportsIncludeWholeBusinessDayAndNetSameWarehouseTransferToZero` | Chưa chạy được: context lỗi Flyway (BUG-02) |
| KT-17 | US10–US11 | Tạo đơn xuất: gộp dòng cùng SKU, hạn giao quá khứ, SKU ngừng bán; khách không xem đơn người khác | UT | `createOrderMergesLines`, `pastDeadline`, `inactiveProduct`, `customerCannotSeeOthersOrder` (4) | Đạt (unit, `79b6300`) |
| KT-18 | US12 | Đề xuất lô FEFO/FIFO, bỏ lô hết hạn; xem đề xuất không giữ chỗ | UT + IT | `suggestionUsesFefoAndSkipsExpired`, `expiredBatchIsNotSuggested`; IT `fefoAndFifoRespectDateBoundsAndNeverReserveOnPreview` | UT đạt (`79b6300`); IT chưa chạy được: `@BeforeAll` đăng nhập `admin` 401 (BUG-03) |
| KT-19 | US13 | Duyệt xuất giữ đúng một lần; thiếu tồn; duyệt lặp | UT | `approveReservesStock`, `approveWithShortage`, `approveTwice` (3) | Đạt (unit, `79b6300`) |
| KT-20 | US13 | Hai đơn cùng tranh tồn: một duyệt được, một bị 409; tổng giữ không vượt tồn | IT | `concurrentApprovalsCannotOverbookAndCancelReleasesOnlyItsReservation` | Chưa chạy được: context lỗi Flyway (BUG-02). Chưa có UT thay thế |
| KT-21 | US13 | Hủy trả đúng phần giữ: hủy trước lấy hàng, không hủy sau bàn giao, bắt buộc lý do | UT | `cancelReleasesReservation`, `cannotCancelHandedOver`, `cancelNeedsReason` (3) | Đạt (unit, `79b6300`) |
| KT-22 | US14–US15 | Lấy hàng và đóng gói: lấy quá số giữ, sai ô/lô, đóng gói khi chưa đủ/đủ | UT | `pickMovesToPicking`, `pickMoreThanReserved`, `pickFromWrongStock`, `packBeforeFullyPicked`, `packWhenFullyPicked` (5) | Đạt (unit, `79b6300`) |
| KT-23 | US14–US15 | Hủy sau khi lấy: không dùng phần đã giữ; chờ xác nhận trả hàng | IT | `pickedCancellationCannotConsumeReservedStock` | Chưa chạy được: context lỗi Flyway (BUG-02) |
| KT-24 | US16 | Phân công tài xế: đơn phải PACKED, trùng mã vận đơn, không phải tài xế, đã có chuyến, phân công lại, chỉ quản lý được phân công | UT | `ShipmentServiceTest`: `assignShipment`, `orderNotPacked`, `duplicateTrackingNo`, `notADriver`, `activeShipmentExists`, `reassignAfterLateShipment`, `onlyManagerCanAssign` (7) | Đạt (unit, `79b6300`) |
| KT-25 | US16–US17 | Tài xế chỉ xem chuyến của mình; mở chuyến người khác bị từ chối | UT | `driverSeesOnlyOwnShipments`, `driverCannotOpenOthersShipment` (2) | Đạt (unit, `79b6300`) |
| KT-26 | US17 | Bàn giao ghi xuất đúng lượng, không ghi trùng; bàn giao khi chưa có chuyến bị chặn | UT | `handoverDispatchesStock`, `handoverWithoutShipment` (2) | Đạt (unit, `79b6300`); chưa có ca bàn giao lặp (GAP-01) |
| KT-27 | US16–US18 | Chuỗi lấy → đóng gói → bàn giao → hoàn hàng, tồn thực/giữ nhất quán; tài xế nhận trễ, giao thất bại, hẹn lại | IT | `pickPackHandoverAndReturnKeepStockConsistent`, `assignmentRejectsOverlapAndOutsideCarrier`, `orderHistoryAndSupportAreScopedToCustomer` | Chưa chạy được: context lỗi Flyway (BUG-02); BUG-01 chưa kiểm chứng |
| KT-28 | US19 | Kiểm kê: lập phiếu theo ô, lưu số hệ thống, nhập số đếm, tính chênh lệch, khóa ô đang kiểm kê | UT/IT | Chưa có (mã đã gỡ ở `8662d2c`) | Chặn — chờ Mạnh, Thành |
| KT-29 | US20 | Duyệt điều chỉnh: sai quyền, số âm, đếm bằng tồn, thiếu/thừa, xung đột giữ chỗ, hủy phiếu, duyệt lại chỉ ghi một lần | UT/IT | Chưa có | Chặn — chờ Mạnh |
| KT-30 | US08–US20 | Kịch bản chung 5 bước (mục 3) | E2E | Gọi API tay hoặc script của người chạy | Chưa chạy; bước 5 Chặn |

### Ca SRS Phụ lục B (dùng làm ca trọng yếu, mã TC nằm trong Excel nhóm — không đính kèm nên chưa đối chiếu được)

| Tình huống SRS | Kịch bản trong file này | Ghi chú |
|---|---|---|
| TC-03.1.2.3a Ô bị khóa giữa duyệt và ghi nhập | KT-10 | Cần ca IT sau khi sửa BUG-01 |
| TC-05.3.1.2b Hai đơn cùng tranh 10 hộp | KT-20, dữ liệu DS-05 | Chỉ có IT |
| TC-07.3.2.2a Tài xế bấm nhận lần hai | KT-26 | API `accept` không có trong mã hiện tại. Ca bàn giao lặp còn thiếu (GAP-01) |
| TC-08.1.2.1b Phân biệt trống với đếm bằng 0 | KT-28, DS-06 | Chặn cho đến khi có kiểm kê |
| TC-09.2.1.1a 100 + 50 + 3 − 32 − 2 = 119 | KT-15, KT-16, DS-07 | Hoàn hàng (+3) chưa có trong mã hiện tại, nên chưa tái tạo trọn vẹn |

## 2. Đối chiếu số lượng: mỗi test thuộc đúng một kịch bản

Số khai báo trong mã (`@Test`) và kịch bản bao phủ. Tổng phải khớp 139.

| Lớp test | Số test | Kịch bản |
|---|---:|---|
| `auth/AuthServiceTest` | 6 | KT-01 |
| `auth/JwtServiceTest` | 6 | KT-01 |
| `user/UserServiceTest` | 14 | KT-02 |
| `catalog/ProductServiceTest` | 8 | `catalog/SupplierServiceTest` | 5 | `location/LocationServiceTest` | 9 | KT-05 |
| `inventory/WarehouseRulesTest` | 7 | KT-06 |
| `inbound/InboundOrderServiceTest` | 21 | KT-07 (8), KT-08 (8), KT-09 (3), KT-10 (2) |
| `inventory/InventoryServiceTest` | 6 | KT-12 |
| `inventory/StockTransferTest` | 6 | KT-13 |
| `inventory/StockAlertTest` | 6 | KT-14 |
| `inventory/ReportServiceTest` | 5 | KT-15 |
| `outbound/OutboundOrderServiceTest` | 17 | KT-17 (4), KT-18 (2), KT-19 (3), KT-21 (3), KT-22 (5) |
| `shipment/ShipmentServiceTest` | 11 | KT-24 (7), KT-25 (2), KT-26 (2) |
| **Cộng unit** | **127** | |
| `controller/WarehouseWorkflowTest` | 12 | KT-03, 04, 10, 11 (2), 16, 18, 20, 23, 27 (3) |
| **Tổng** | **139** | |

Kiểm tra: 8 + 8 + 3 + 2 = 21 (inbound); 4 + 2 + 3 + 3 + 5 = 17 (outbound); 7 + 2 + 2 = 11 (shipment). IT: KT-03 (1) + KT-04 (1) + KT-10 (1) + KT-11 (2) + KT-16 (1) + KT-18 (1) + KT-20 (1) + KT-23 (1) + KT-27 (3) = 12.
Các ca UI (16) nằm trong `docs/test/ui/cases.md`, không tính vào 139.

## 3. Kịch bản E2E chung (KT-30)

Dùng **một SKU mới, tồn đầu 0, không giao dịch khác** trên CSDL thử. Ở mỗi bước lưu số thực, số giữ, số khả dụng và mã chứng từ vào `evidence/`. Số trong bảng là kết quả **kỳ vọng**, cột đo được để trống.

| Bước | Thao tác (API hiện có, vai trò) | Thực | Giữ | Khả dụng | Đo được | Chứng từ |
|---|---|---:|---:|---:|---|---|
| 1 | `POST /inbound-orders` (staff) → `/receive` (staff) → `/confirm` (manager) nhập 10; gửi `/confirm` lần hai | 10 | 0 | 10 | | |
| 2 | `POST /outbound-orders` 4 (customer) → `/approve` (manager) | 10 | 4 | 6 | | |
| 3 | `POST /outbound-orders/{id}/cancel` (manager) trước khi lấy hàng | 10 | 0 | 10 | | |
| 4 | Tạo đơn mới 4 → approve → `/pick` → `/pack` (staff) → `POST /shipments` gán driver (manager) → `/handover` (staff) | 6 | 0 | 6 | | |
| 5 | Kiểm kê thấy 5, quản lý duyệt điều chỉnh −1 | 5 | 0 | 5 | | **Chặn** (US19–US20) |

Cuối kỳ: đối chiếu `GET /reports/stock-summary` với 0 + 10 − 4 − 1 = 5. Nếu bước 5 còn chặn, báo cáo giữ số đo sau bước 4 (kỳ vọng 6 = 0 + 10 − 4) và ghi bước cuối bị chặn.

Điểm cần quan sát thêm:
- Bước 1, lần xác nhận hai: tồn vẫn 10 và `GET /movements?referenceNo=<mã phiếu>` có đúng một dòng IN.
- Bước 4: sau `/handover` có đúng một bút toán OUT theo mã chứng từ; gọi `/handover` lần hai bị từ chối hoặc không ghi thêm (ghi đúng hành vi thực tế, đây là GAP-01).
- Bước 2: vai trò sai (`staff` gọi `/approve`) phải trả 403.

## 4. Ca mẫu kiểm kê cho Mạnh (US19–US20)

10 đơn vị, không giữ chỗ, đếm 8. Trước duyệt còn 10. Sau duyệt còn 8 với một bút toán −2. Duyệt lại vẫn 8. Các ca biên cần thêm: đếm = tồn (không chênh lệch, không bút toán), đếm 0 khác với để trống, đếm thấp hơn lượng đang giữ (phải bị từ chối), duyệt bằng staff (403). Khi có API, thêm test tích hợp rồi cập nhật KT-28/29.
