import {h} from "../../utils/dom.js";
import {APP_NAME} from "./header.js";

export const APP_VERSION = "1.0";

/** Chân trang cố định cho mọi trang sau đăng nhập. */
export function appFooter() {
    return h("footer", {class: "app-footer"},
        h("span", {}, "© " + new Date().getFullYear() + " " + APP_NAME),
        h("span", {}, "Hệ thống quản lý kho · phiên bản " + APP_VERSION));
}
