import {outboundPages} from "../outbound-statuses.js";
import {h} from "../utils/dom.js";
import {label} from "../utils/format.js";
import {href} from "../utils/routes.js";

export function outboundStatusNav(currentPage, filters = {}) {
    return h("nav", {class: "outbound-status-nav", "aria-label": "Trạng thái đơn xuất"},
        outboundPages.map(({page, status}) => h("a", {
            href: href(page, filters),
            "aria-current": page === currentPage ? "page" : null,
        }, status ? label(status) : "Tất cả")));
}
