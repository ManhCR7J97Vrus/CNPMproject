# Kiểm thử giao diện — Nguyễn Hải Đăng

| Tài liệu | Việc |
|---|---|
| [`cases.md`](cases.md) | 16 ca: mã, US, vai trò, dữ liệu, bước, mong đợi. Cột thực tế đang để trống |
| [`regression.md`](regression.md) | Ca bắt buộc chạy lại trên bản cuối |
| [`bug-handoff.md`](bug-handoff.md) | Mẫu chuyển lỗi cho Việt Anh |
| [`../../ui/role-matrix.md`](../../ui/role-matrix.md) | Quyền theo menu và API |
| [`../../ui/wireframes.html`](../../ui/wireframes.html) | Wireframe sửa được |

`mvn test` xác nhận luật ở service (đăng nhập, khóa tài khoản, khách không xem đơn người khác, tài xế không xem chuyến người khác). Các ca trong `cases.md` vẫn phải bấm trên trình duyệt vì checklist không tính MockMvc là ca UI.
