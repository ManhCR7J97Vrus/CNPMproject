# US20 • Duyệt đúng một lần và bảo toàn số dư

## Mở phiếu và giữ ổn định số đếm

Khi quản lý mở phiếu, kiểm tra quyền, khóa bản ghi vị trí, kiểm tra ô hoạt động, chưa khóa, có tồn và chưa có phiếu mở. Đọc các số dư dưới khóa ghi theo thứ tự ID ổn định. Lưu phiếu và toàn bộ dòng trong một giao dịch ngắn. Khi hoàn tất, trả khóa giao dịch cho MySQL. Trạng thái COUNTING hoặc SUBMITTED tiếp tục bảo vệ ô trong thời gian con người đếm hàng.

Mọi đường ghi tồn cần dùng chung quy ước khóa. Đề xuất lấy khóa ghi chung nếu đang sử dụng, khóa các vị trí theo ID tăng dần, sau đó khóa phiếu và số dư theo thứ tự nhất quán. Nếu cần đọc trước để xác định ô, kiểm tra lại quan hệ và trạng thái dưới khóa. Dùng phép đọc khóa thấy dữ liệu mới nhất. Kiểm tra phiếu mở trước khi ghi, kể cả khi lô đích chưa có dòng inventory.

| Điểm cần rà trong StockLedger | Ô phải kiểm tra | Rủi ro nếu bỏ qua |
|---|---|---|
| putAway | Đích | Nhận thêm lô giữa lúc đếm |
| reserve, release | Ô giữ hàng | Lượng giữ khác snapshot |
| dispatch | Nguồn | Giao hàng khiến số đếm giảm |
| move | Cả nguồn và đích | Chuyển ô làm lệch hai phiếu |
| adjust | Ô được duyệt | Ghi trùng hoặc vượt quyền |

Chỉ cho phép điều chỉnh của chính phiếu đang được duyệt dưới khóa. Rà thêm những nơi sửa trực tiếp inventory ngoài sổ. Nếu kiểm tra xung đột thất bại, hoàn tác cả thay đổi trạng thái đơn và số dư của giao dịch liên quan.

[StockWriteLock](../../../warehouse/src/main/java/com/warehouse/service/impl/StockWriteLock.java) có chế độ khóa trong một JVM và chế độ cần bảng stock_write_lock. Kiểm tra chế độ thực tế và sự hiện diện của bảng trước khi dựa vào nó. Hai tiến trình Java có hai khóa cục bộ độc lập. [InventoryRepository](../../../warehouse/src/main/java/com/warehouse/repository/InventoryRepository.java) đã có các phép đọc khóa ghi cho dòng tồn. Khóa vị trí còn giúp bảo vệ trường hợp thêm dòng mới.

## Duyệt phiếu

1. Kiểm tra MANAGER từ phiên và khóa theo quy ước trên. Chỉ SUBMITTED được chuyển sang APPROVED. Đề xuất trả 409 khi duyệt lại, UI tải lại phiếu đã xử lý.
2. So lại tập lô, tồn và giữ chỗ với snapshot. Từ chối khi có thay đổi, thiếu dòng, số đếm nhỏ hơn lượng giữ hoặc chênh lệch thiếu lý do. Xác thực tất cả các dòng trước khi ghi.
3. Với mỗi dòng lệch, truyền **số đếm cuối** cho [StockLedger.adjust](../../../warehouse/src/main/java/com/warehouse/service/impl/StockLedger.java). Ví dụ truyền 8 khi tồn 10. Hàm tự tính −2, kiểm tra mức giữ, cập nhật số dư và ghi ADJUST theo mã phiếu. Truyền −2 làm số đếm sẽ sai. Dòng bằng tồn bỏ qua.
4. Giữ số trước và sau ở expected_qty và counted_qty. Ghi người duyệt, thời điểm, ghi chú và trạng thái cùng giao dịch với biến động. Lỗi tại bất kỳ dòng nào phải hoàn tác tất cả. Phiếu vẫn SUBMITTED sau rollback.
5. Khi giao dịch thành công, khóa nghiệp vụ của phiếu hết hiệu lực. Tôn trọng cờ khóa thủ công đang có. Khi hủy từ COUNTING hoặc SUBMITTED, lưu lý do, người và giờ, chuyển CANCELLED và giữ nguyên sổ.

## Hai người cùng bấm duyệt

| Mốc | Yêu cầu A | Yêu cầu B | Kết quả đã commit |
|---|---|---|---|
| 1 | Khóa phiếu SUBMITTED | Đợi khóa | 10, chưa ghi |
| 2 | Chuẩn bị ghi 8 và ADJUST −2 | Đợi khóa | 10, chưa ghi |
| 3 | Commit APPROVED | Đọc lại dưới khóa | 8, một bút toán |
| 4 | Trả thành công | Thấy APPROVED, dừng | 8, một bút toán |

Nếu A rollback, B phải đọc lại phiếu và thẩm định từ đầu. Khi duyệt cạnh tranh với hủy, chỉ một trạng thái cuối được phép tồn tại. Đối chiếu sổ theo mã phiếu, lô và ô.

## Hàng hỏng

Hàng vẫn trong ô nhưng hỏng cần được phân biệt với hàng thiếu. Ghi nhận lý do và chuyển quản lý xác nhận cách tính số đếm. Nếu hàng còn hiện diện, tránh vừa trừ do thiếu vừa trừ khi hủy. StockLedger.move hiện từ chối chế độ cách ly. Nhóm cần chốt quy trình cách ly hoặc tiêu hủy và cách xử lý phần đã giữ trước khi nghiệm thu đầy đủ US20.

[Ca cạnh tranh và rollback](tests.md) · [Mục lục](README.md)
