import {logout, requireRole, roleName} from "../auth.js";
import {navigation} from "../navigation.js";
import {h} from "../utils/dom.js";
import {href} from "../utils/routes.js";
import {button} from "./button.js";
import {notice} from "./feedback.js";
import {logo} from "./brand.js";
import {outboundPages} from "../outbound-statuses.js";

export function sideNav(account) {
    const current = location.pathname.split("/").pop();
    const active = ({
        "inbound-form.html": "inbound-list.html", "inbound-detail.html": "inbound-list.html",
        "inbound-receive.html": "inbound-list.html", "outbound-form.html": "outbound-list.html",
        "outbound-detail.html": "outbound-list.html",
        ...Object.fromEntries(outboundPages.map(({page}) => [page, "outbound-list.html"])),
    })[current] ?? current;
    const nav = h("nav", {class: "side-nav", "aria-label": "Phân hệ"});
    for (const [page, text, visible] of navigation) {
        if (visible && !visible.includes(account.role)) continue;
        nav.append(h("a", {href: href(page), "aria-current": page === active ? "page" : null}, text));
    }
    return nav;
}

export function appHeader(account) {
    const header = h("header", {class: "app-header"},
        h("a", {class: "brand", href: href("dashboard.html")}, logo(), h("span", {}, "Kho trung chuyển")),
        h("div", {class: "header-account"},
            h("a", {class: "account-profile", href: href("profile.html"), "aria-label": "Mở hồ sơ cá nhân"},
                account.fullName ?? account.username),
            h("span", {}, "· " + roleName[account.role]), button("Đăng xuất", logout)));
    return header;
}

export function mount(title, roles, render) {
    const account = requireRole(roles);
    if (!account) return;
    const main = document.querySelector("main");
    const nav = sideNav(account);
    const header = appHeader(account);
    const shell = h("div", {class: "shell"}, nav);
    main.before(header, shell);
    shell.append(main);
    main.classList.add("page-content");
    const heading = typeof title === "function" ? title(account) : title;
    document.title = heading + " | Kho trung chuyển";
    const content = h("div", {class: "page-content"});
    main.replaceChildren(h("h1", {}, heading), content);

    async function refresh(message) {
        content.replaceChildren(h("p", {class: "muted", role: "status"}, "Đang tải…"));
        try {
            const view = await render(account, refresh);
            content.replaceChildren(message ? notice(message) : nullNotice(), view);
        } catch (error) {
            content.replaceChildren(notice(error.message || "Không tải được dữ liệu", true),
                button("Thử lại", () => refresh()));
        }
    }

    refresh();
}

function nullNotice() {
    return document.createDocumentFragment();
}
