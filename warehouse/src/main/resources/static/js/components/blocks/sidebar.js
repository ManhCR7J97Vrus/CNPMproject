import {navigation} from "../../navigation.js";
import {outboundPages} from "../../outbound-statuses.js";
import {h} from "../../utils/dom.js";
import {href} from "../../utils/routes.js";

// Trang con được tô sáng theo mục cha trên menu.
const parentPages = {
    "inbound-form.html": "inbound-list.html", "inbound-detail.html": "inbound-list.html",
    "inbound-receive.html": "inbound-list.html", "outbound-form.html": "outbound-list.html",
    "outbound-detail.html": "outbound-list.html",
    ...Object.fromEntries(outboundPages.map(({page}) => [page, "outbound-list.html"])),
};

export function currentPage() {
    return location.pathname.split("/").pop();
}

/** Mục menu ứng với trang hiện tại: [trang, nhãn] hoặc null. */
export function activeSection(page = currentPage()) {
    const target = parentPages[page] ?? page;
    const entry = navigation.find(([item]) => item === target);
    return entry ? [entry[0], entry[1]] : null;
}

/** Menu bên trái, chỉ hiện các mục vai trò hiện tại được dùng. */
export function sideNav(account) {
    const active = activeSection()?.[0];
    const nav = h("nav", {class: "side-nav", id: "side-nav", "aria-label": "Phân hệ"});
    for (const [page, text, visible] of navigation) {
        if (visible && !visible.includes(account.role)) continue;
        nav.append(h("a", {href: href(page), "aria-current": page === active ? "page" : null}, text));
    }
    return nav;
}
