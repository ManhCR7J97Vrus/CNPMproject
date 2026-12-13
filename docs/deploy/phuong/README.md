# Hồ sơ triển khai của Nguyễn Hữu Phương

Ngày lập 13/12/2026. Phạm vi được giao gồm hướng dẫn chạy, cấu hình, sao lưu và khôi phục, Component Diagram và Deployment Diagram. Hồ sơ dựa trên snapshot Git `43a1bc4`. Người dùng chỉ định Nguyễn Hữu Phương phụ trách nhóm đầu việc này.

| Tài liệu | Nội dung |
|---|---|
| [Hướng dẫn triển khai](deployment-guide.md) | Môi trường, cấu hình, chạy Compose và kiểm tra sau khởi động |
| [Sao lưu và khôi phục](backup-restore.md) | Quy trình đề xuất, điều kiện chạy và cách đối chiếu dữ liệu |
| [Biên bản xác minh](verification.md) | Bằng chứng từ Git, kết quả thực thi và việc chờ xác nhận |
| [Component Diagram](component.svg) | Các thành phần và giao tiếp trong ứng dụng |
| [Deployment Diagram](deployment.svg) | Thiết bị người dùng, Docker Engine, mạng và volume |

Ảnh PNG dùng để chèn báo cáo gồm [Component Diagram](component.png) và [Deployment Diagram](deployment.png).

## Kiến trúc thành phần

![Component Diagram](component.svg)

## Môi trường triển khai

![Deployment Diagram](deployment.svg)

Các hình mô tả snapshot 43a1bc4 có 13 bảng nghiệp vụ và một view. Kiểm kê chưa được tích hợp tại mốc này nên chưa nằm trong sơ đồ. Main đã bổ sung backend kiểm kê sau mốc thử, hồ sơ này ghi nhận kết quả của snapshot đã chạy.

## Bàn giao nhóm

- Việt Anh đối chiếu môi trường kiểm thử, phiên bản và kết quả API sau khi nhóm cho chạy thử.
- Thành đối chiếu schema nếu có tích hợp kiểm kê. Hồ sơ này giữ mốc schema 13 bảng đã commit.
- Người quản lý môi trường demo cung cấp URL và cách cấp tài khoản cho người chấm khi có.

Chưa có xác nhận chéo của các thành viên. Không ghi môi trường cá nhân của thành viên thành môi trường chung khi chưa thống nhất.
