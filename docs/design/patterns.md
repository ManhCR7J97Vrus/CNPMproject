# Tài liệu Mẫu thiết kế & Rà soát luồng Xuất kho (US10 – US15)

## 1. Bảng đối chiếu các mẫu thiết kế (Design Patterns)

| Mẫu thiết kế | Phạm vi / Cơ chế | Lớp đại diện (Class) | Phương thức / Thành phần | Mục đích & Minh chứng trong mã nguồn |
| :--- | :--- | :--- | :--- | :--- |
| **Singleton** | Spring IoC Container (`singleton` scope mặc định) | `SecurityConfig`<br>`OutboundOrderServiceImpl`<br>`PickingPlanner`<br>`StockLedger`<br>`StockWriteLock` | `@Bean passwordEncoder()`<br>`@Bean filterChain(...)`<br>`@Service`, `@Component` | Mỗi bean chỉ được Spring khởi tạo một thực thể duy nhất trong `ApplicationContext` để dùng chung cho mọi luồng HTTP, tiết kiệm tài nguyên khởi tạo `BCryptPasswordEncoder` và đồng bộ khóa `ReentrantLock` trong `StockWriteLock`. |
| **MVC** | Phân tách tầng giao diện, điều khiển và dữ liệu | **View:** `pages/outbound-detail.html`, `js/pages/outbound-detail.js`<br>**Controller:** `OutboundOrderController`<br>**Model/DTO:** `OutboundOrder`, `OutboundOrderResponse` | `suggest()`, `approveOrder()`, `pickOrder()`, `packOrder()` | Tách biệt giao diện người dùng (HTML/JS gọi REST API) khỏi tầng điều phối HTTP (`/api/v1/outbound-orders`) và tầng nghiệp vụ/dữ liệu (`OutboundOrderServiceImpl`, Entity). |
| **Repository** | Spring Data JPA + Query khóa bi quan | `OutboundOrderRepository`<br>`OutboundItemRepository`<br>`InventoryRepository`<br>`InventoryMovementRepository` | `findByIdForUpdate()`<br>`findByBatchProductIdAndQtyOnHandGreaterThanForUpdate()`<br>`append(...)` | Đóng gói toàn bộ truy vấn SQL/JPQL xuống MySQL, hỗ trợ khóa mức dòng (`PESSIMISTIC_WRITE` / `FOR UPDATE`) khi duyệt đơn xuất để chống giữ quá tồn khi nhiều quản lý duyệt đồng thời. |
| **Strategy** | Lựa chọn thuật toán sắp xếp lô động theo thuộc tính sản phẩm | `PickingPlanner`<br>`SecurityConfig` (`PasswordEncoder`) | `candidates(Product, boolean)`<br>`passwordEncoder()` | Thay đổi linh hoạt chiến lược chọn lô xuất (**FEFO** cho sản phẩm có hạn sử dụng, **FIFO** cho sản phẩm không hạn) và chiến lược mã hóa mật khẩu (`BCryptPasswordEncoder`) mà không làm thay đổi luồng duyệt đơn. |
| **Observer** | Spring Application Events gắn với giao dịch duyệt đơn | `OutboundOrderServiceImpl`<br>`OutboundApprovedEvent`<br>`OutboundApprovalNotificationListener` | `ApplicationEventPublisher.publishEvent(...)`<br>`@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)` | Ghi một dòng log nội bộ sau khi giao dịch duyệt đơn thành công. Xem mục 6 để đối chiếu mã nguồn và kiểm thử. |

---

## 2. Phân tích cơ chế chọn Comparator trong `PickingPlanner`

Trong lớp `com.warehouse.service.impl.PickingPlanner`, phương thức `candidates(Product product, boolean lockRows)` lọc và sắp xếp các dòng tồn kho (`Inventory`) qua 3 bước:

1. **Lọc lô đủ điều kiện (`ledger.available(row) > 0`):** Chỉ giữ lại các dòng tồn mà lô có trạng thái `BatchStatus.OK`, đúng điều kiện bảo quản của ô chứa (`StorageRules.accepts`), chưa hết hạn so với ngày hiện tại (`ledger.today()`) và còn lượng khả dụng chưa giữ chỗ (`qtyOnHand - qtyReserved > 0`).
2. **Xây dựng bộ so sánh FIFO chuẩn (`received`):**
   - Sắp xếp tăng dần theo thời điểm nhập kho của lô `batch.getReceivedAt()` (`Comparator.nullsLast(Comparator.naturalOrder())`).
   - Nếu trùng thời điểm nhập, sắp xếp tiếp theo mã lô (`batchNo`), mã vị trí ô (`location.code`) và `inventory.id` để đảm bảo thứ tự xác định tuyệt đối (deterministic).
3. **Chọn chiến lược FEFO hoặc FIFO dựa trên `product.isHasExpiry()`:**
   - **Khi `product.isHasExpiry() == true` (FEFO — First Expired, First Out):** Sử dụng `Comparator.comparing(row -> row.getBatch().getExpiryDate(), Comparator.nullsLast(Comparator.naturalOrder())).thenComparing(received)`. Các lô có hạn sử dụng gần nhất được xuất trước; nếu hai lô cùng ngày hết hạn thì áp dụng tiếp thứ tự FIFO (`received`).
   - **Khi `product.isHasExpiry() == false` (FIFO — First In, First Out):** Sử dụng trực tiếp bộ so sánh `received` để xuất lô nhập kho sớm nhất trước.

---

## 3. Phân tích `PasswordEncoder` trong `SecurityConfig`

- **Khai báo Bean:** Trong `com.warehouse.config.SecurityConfig`, phương thức `@Bean PasswordEncoder passwordEncoder()` khởi tạo và trả về đối tượng `org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder`.
- **Ý nghĩa thiết kế:** Các lớp nghiệp vụ xác thực và quản lý tài khoản (`AuthServiceImpl`, `UserServiceImpl`, `AccountBootstrap`) chỉ phụ thuộc vào interface `org.springframework.security.crypto.password.PasswordEncoder` (`encode`, `matches`) thay vì phụ thuộc trực tiếp vào lớp cài đặt cụ thể. Cách thiết kế này giúp tách biệt cơ chế băm mật khẩu khỏi logic nghiệp vụ và cho phép thay đổi thuật toán băm tại một điểm cấu hình duy nhất.

---

## 4. Kết quả rà soát nghiệp vụ US10 – US15

- **US10 (Tạo đơn xuất):** Khách hàng (`ROLE_CUSTOMER`) tạo đơn qua `POST /api/v1/outbound-orders`; hệ thống gộp các dòng trùng `productId`, kiểm tra sản phẩm đang hoạt động (`active = true`), hạn giao hợp lệ và sinh mã `DX-...` ở trạng thái `NEW`.
- **US11 (Phân quyền xem đơn):** Khách hàng chỉ xem được đơn của chính mình (`orders.findByCustomerId` và kiểm tra `visibleOrder`); nhân viên và quản lý xem toàn bộ hàng đợi xử lý (`workQueue()`).
- **US12 (Duyệt xuất & Giữ chỗ đồng thời):** Quản lý (`ROLE_MANAGER`) duyệt qua `POST /api/v1/outbound-orders/{id}/approve`. Hệ thống dùng `StockWriteLock.acquire()` kết hợp khóa bi quan `findByIdForUpdate` và `findByBatchProductIdAndQtyOnHandGreaterThanForUpdate` để chặn duyệt lặp và ngăn giữ vượt quá tồn khả dụng.
- **US13 (Lấy hàng & Đóng gói):** Nhân viên xác nhận lấy hàng qua `POST /{id}/pick` (kiểm tra đúng lô/ô đã phân bổ, kiểm tra lô chưa hết hạn tại thời điểm lấy và không vượt số giữ chỗ); chỉ cho phép đóng gói (`POST /{id}/pack`) khi đã lấy đủ 100% số lượng giữ chỗ.
- **US14 (Quy tắc ưu tiên xử lý / xuất kho — Mức Should):**
  - *Hiện trạng trong mã nguồn:* Đã hỗ trợ sắp xếp hàng đợi công việc theo độ ưu tiên đơn (`Priority.EXPRESS` trước `STANDARD`, sau đó đến `deliveryDeadline`) trong `OutboundOrderServiceImpl.workQueue()` và sắp xếp lô theo FEFO/FIFO trong `PickingPlanner`.
  - *Ghi chú phạm vi:* Chưa có quy tắc nghiệp vụ được duyệt cho cơ chế tự động ưu tiên chiếm giữ tồn kho hoặc tái phân bổ tự động cho đơn `EXPRESS` khi tồn kho khan hiếm. Phần mở rộng này được ghi nhận tách riêng theo phân loại **Should** của kế hoạch Nhóm 19.
- **US15 (Hủy đơn & Phân bổ lại):** Cho phép hủy đơn (`POST /{id}/cancel`, bắt buộc có lý do) trước khi bàn giao (`HANDED_OVER`) và hoàn trả đúng phần tồn đang giữ (`MovementType.RELEASE`).

---

## 5. Sơ đồ tuần tự duyệt xuất kho (Sequence Diagram)

![Sequence Diagram Duyệt xuất kho](outbound-approve-sequence.png)

## 6. Observer khi duyệt đơn xuất kho

Sau khi giữ tồn và chuyển đơn từ `NEW` sang `APPROVED`, [`approveOrder()`](../../warehouse/src/main/java/com/warehouse/service/impl/OutboundOrderServiceImpl.java) phát [`OutboundApprovedEvent`](../../warehouse/src/main/java/com/warehouse/event/OutboundApprovedEvent.java) trong giao dịch hiện tại. Sự kiện chỉ chứa ID đơn, mã đơn và ID người duyệt. Nếu thiếu tồn hoặc đơn đã được duyệt, phương thức dừng trước bước phát sự kiện.

Spring chỉ gọi [`OutboundApprovalNotificationListener.onApproved()`](../../warehouse/src/main/java/com/warehouse/listener/OutboundApprovalNotificationListener.java) sau khi giao dịch commit thành công. Listener ghi log mức `INFO` và bỏ qua sự kiện nếu giao dịch rollback hoặc không có giao dịch. Phạm vi thông báo hiện tại chỉ gồm log nội bộ, chưa có thông báo trên giao diện hay email.

### Kiểm thử ngày 13/12/2026

Chạy `mvn test` với Java 17, Maven 3.9.11 và MySQL 8.4.11 tạm trên bản triển khai dựa trên `7fb0f5a`. Tổng cộng 167/167 ca đạt, không bỏ qua ca nào.

| Bộ kiểm thử | Nội dung đối chiếu |
| --- | --- |
| [OutboundOrderServiceTest](../../warehouse/src/test/java/com/warehouse/outbound/OutboundOrderServiceTest.java) | Duyệt thành công phát đúng một sự kiện với đủ ba trường. Thiếu tồn hoặc duyệt lặp không phát sự kiện. |
| [OutboundApprovalNotificationListenerTest](../../warehouse/src/test/java/com/warehouse/outbound/OutboundApprovalNotificationListenerTest.java) | Dùng Spring với kết nối JDBC giả lập. Listener chỉ chạy một lần sau commit, không chạy trước commit, sau rollback hoặc ngoài giao dịch. |
| [WarehouseWorkflowTest](../../warehouse/src/test/java/com/warehouse/controller/WarehouseWorkflowTest.java) | Bật `WAREHOUSE_MYSQL_TEST=true` trên instance MySQL tạm đã nạp `backupdata.sql`. Cả 12 ca tích hợp đạt. Đối chiếu riêng sau khi chạy cho thấy 5 đơn mới được duyệt khớp với 5 dòng log theo cả ba trường. |
