import {requireRole} from "../auth.js";
import {h} from "../utils/dom.js";
import {button} from "./button.js";
import {notice} from "./feedback.js";
import {APP_NAME, appFooter, appHeader, pageHeader, sideNav} from "./blocks/index.js";

// Giữ export cũ để các trang đang import từ shell.js / ui.js không phải sửa.
export {appHeader, sideNav} from "./blocks/index.js";

/**
 * Dựng khung trang chung quanh thẻ <main>: header, sidebar, đầu nội dung, footer.
 * Mỗi trang chỉ cần cung cấp phần nội dung qua hàm render.
 */
export function mount(title, roles, render) {
    const account = requireRole(roles);
    if (!account) return;
    const main = document.querySelector("main");
    const shell = h("div", {class: "shell"}, sideNav(account));
    main.before(appHeader(account), shell);
    shell.append(main);
    shell.after(appFooter());
    main.classList.add("page-content");
    const heading = typeof title === "function" ? title(account) : title;
    document.title = heading + " | " + APP_NAME;
    const content = h("div", {class: "page-content"});
    main.replaceChildren(pageHeader(heading), content);

    async function refresh(message) {
        content.replaceChildren(h("p", {class: "muted", role: "status"}, "Đang tải…"));
        try {
            const view = await render(account, refresh);
            content.replaceChildren(message ? notice(message) : document.createDocumentFragment(), view);
        } catch (error) {
            content.replaceChildren(notice(error.message || "Không tải được dữ liệu", true),
                button("Thử lại", () => refresh()));
        }
    }

    refresh();
}
