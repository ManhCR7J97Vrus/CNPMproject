import {api, put} from "../api.js";
import {roleName, saveSession, session} from "../auth.js";
import {appHeader, details, mount, panel, stack} from "../components/ui.js";
import {editor} from "../components/editor.js";

mount("Hồ sơ cá nhân", null, async (account, refresh) => {
    const profile = await api("/users/me");
    const specs = [
        ["fullName", "Họ và tên", {required: true, maxlength: 100, autocomplete: "name"}],
        ["email", "Email", {type: "email", maxlength: 100, autocomplete: "email"}],
        ["phone", "Số điện thoại", {type: "tel", maxlength: 20, autocomplete: "tel"}],
        ["addr", "Địa chỉ", {type: "textarea", maxlength: 255, autocomplete: "street-address"}],
    ];
    return stack(
        panel("Thông tin tài khoản", details([
            ["Tên đăng nhập", profile.username], ["Vai trò", roleName[profile.role]],
        ])),
        editor("Chỉnh sửa thông tin cá nhân", specs, profile, async data => {
            const saved = await put("/users/me", data);
            saveSession({...session(), username: saved.username, fullName: saved.fullName, role: saved.role});
            document.querySelector(".app-header").replaceWith(appHeader(session()));
            await refresh("Đã cập nhật hồ sơ cá nhân.");
        }, "Lưu thay đổi"));
});
