import {api, del, post, put} from "../api.js";
import {roleName} from "../auth.js";
import {actionLink, button, h, idParam, link, mount, panel, stack, table} from "../components/ui.js";
import {editor, optionalText, requiredText} from "../components/editor.js";

mount("Tài khoản", ["ADMIN"], async (account, refresh) => {
    const id = idParam();
    const users = await api("/users");
    const selected = users.find(user => user.id === id);
    const roles = ["ADMIN", "MANAGER", "STAFF", "CUSTOMER", "DRIVER"]
        .map(role => [role, roleName[role]]);
    const fields = [["username", "Tên đăng nhập", {
        ...requiredText,
        maxlength: 50,
        disabled: Boolean(selected)
    }], ...(!selected ? [["password", "Mật khẩu", {
        type: "password",
        required: true,
        maxlength: 72
    }]] : []), ["fullName", "Họ và tên", {...requiredText, maxlength: 100}], ["email", "Email", {
        ...optionalText,
        maxlength: 100,
        type: "email"
    }], ["phone", "Số điện thoại", {...optionalText, maxlength: 20}], ["addr", "Địa chỉ", {
        ...optionalText,
        maxlength: 255
    }], ["role", "Vai trò", {
        opts: roles,
        required: true,
        value: "STAFF"
    }], ...(selected ? [["active", "Hoạt động", {type: "checkbox"}]] : []),];
    const remove = selected?.active && selected.username !== account.username ? panel(null, button("Xóa tài khoản", async () => {
        if (!window.confirm("Xóa tài khoản " + selected.username + "? Tài khoản sẽ bị vô hiệu hóa để giữ lịch sử kho.")) return;
        try {
            await del("/users/" + selected.id);
            history.replaceState(null, "", location.pathname);
            await refresh("Đã xóa tài khoản bằng cách vô hiệu hóa.");
        } catch (error) {
            window.alert(error.message || "Không xóa được tài khoản.");
        }
    }, "danger-action")) : null;
    return stack(panel("Danh sách người dùng", table([["Tên đăng nhập", row => link(row.username, "users.html", {id: row.id})], ["Họ và tên", "fullName"], ["Vai trò", row => roleName[row.role]], ["Trạng thái", row => row.active ? "Hoạt động" : "Đã vô hiệu hóa"],], users), selected ? h("div", {class: "top-gap"}, actionLink("Tạo tài khoản", "users.html")) : null), editor(selected ? "Sửa tài khoản " + selected.username : "Tạo tài khoản", fields, selected ?? {}, async data => {
        if (selected) await put("/users/" + selected.id, data); else await post("/users", data);
        await refresh(selected ? "Đã lưu tài khoản." : "Đã tạo tài khoản.");
    }), remove);
});
