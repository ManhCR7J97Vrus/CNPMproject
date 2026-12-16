import {logout, roleName} from "../../auth.js";
import {h} from "../../utils/dom.js";
import {href} from "../../utils/routes.js";
import {button} from "../button.js";
import {logo} from "../brand.js";

export const APP_NAME = "Kho trung chuyển";

/** Thanh đầu trang: logo, tên hệ thống, tài khoản đang đăng nhập và nút đăng xuất. */
export function appHeader(account) {
    return h("header", {class: "app-header"},
        h("a", {class: "brand", href: href("dashboard.html")}, logo(), h("span", {}, APP_NAME)),
        h("div", {class: "header-account"},
            h("a", {class: "account-profile", href: href("profile.html"), "aria-label": "Mở hồ sơ cá nhân"},
                account.fullName ?? account.username),
            h("span", {}, "· " + roleName[account.role]), button("Đăng xuất", logout)));
}
