import {h} from "../../utils/dom.js";
import {href} from "../../utils/routes.js";
import {activeSection, currentPage} from "./sidebar.js";

/**
 * Đầu nội dung: breadcrumb (Tổng quan › mục cha) và tiêu đề trang.
 * actions là các nút hoặc liên kết đặt bên phải tiêu đề, có thể bỏ trống.
 */
export function pageHeader(title, actions = []) {
    const crumbs = [["dashboard.html", "Tổng quan"]];
    const section = activeSection();
    if (section && section[0] !== "dashboard.html") crumbs.push(section);
    const trail = crumbs.filter(([page]) => page !== currentPage());
    return h("div", {class: "page-header"},
        trail.length ? h("nav", {class: "breadcrumb", "aria-label": "Vị trí trang"},
            h("ol", {}, trail.map(([page, text]) => h("li", {}, h("a", {href: href(page)}, text))),
                h("li", {"aria-current": "page"}, title))) : null,
        h("div", {class: "page-header-row"}, h("h1", {}, title),
            actions.length ? h("div", {class: "page-actions"}, actions) : null));
}
