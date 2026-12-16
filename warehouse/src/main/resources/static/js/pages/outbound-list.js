import {api} from "../api.js";
import {outboundPages} from "../outbound-statuses.js";
import {outboundStatusNav} from "../components/outbound.js";
import {
    actionLink, badge, dateTime, fields, form, h, href, inline, input, label, link,
    mount, notice, outboundRoles, panel, param, stack, table, textValue
} from "../components/ui.js";

const pageName = location.pathname.split("/").pop();
const current = outboundPages.find(({page}) => page === pageName) ?? outboundPages[0];
const initial = Object.fromEntries(["from", "to", "reference"].map(key => [key, param(key)])
    .filter(([, value]) => value));
const legacyPage = outboundPages.find(({status}) => status && status === param("status"));

if (current.status === null && legacyPage) {
    location.replace(href(legacyPage.page, initial));
} else {
    mount(account => (account.role === "CUSTOMER" ? "Đơn của tôi" : "Đơn xuất kho")
        + " · " + (current.status ? label(current.status) : "Tất cả"), outboundRoles, async account => {
        const customer = account.role === "CUSTOMER";
        const tabs = h("div", {}, outboundStatusNav(current.page, initial));
        const output = panel(null);
        output.classList.add("outbound-results");

        async function load(filters) {
            if (filters.from && filters.to && filters.from > filters.to) {
                throw new Error("Ngày bắt đầu phải trước hoặc bằng ngày kết thúc");
            }
            const rows = await api("/outbound-orders", {query: {...filters, status: current.status}});
            output.replaceChildren(table([
                ["Mã đơn", order => link(order.orderNo, "outbound-detail.html", {id: order.id})],
                ...(!customer ? [["Khách hàng", "customerName"]] : []),
                ["Dịch vụ", order => label(order.priority)],
                ["Hạn giao", order => dateTime(order.deliveryDeadline)],
                ["Ngày tạo", order => dateTime(order.createdAt)],
                ...(!current.status ? [["Trạng thái", order => badge(order.status)]] : []),
            ], rows, "Chưa có đơn phù hợp."));
            tabs.replaceChildren(outboundStatusNav(current.page, filters));
            history.replaceState(null, "", href(current.page, filters));
        }

        const search = form(fields(
            input("Từ ngày tạo", "from", {type: "date", value: initial.from}),
            input("Đến ngày tạo", "to", {type: "date", value: initial.to}),
            input("Mã đơn", "reference", {value: initial.reference})), "Lọc đơn", async element => {
            const filters = Object.fromEntries(["from", "to", "reference"]
                .map(key => [key, textValue(element, key)]).filter(([, value]) => value));
            await load(filters);
        });
        try {
            await load(initial);
        } catch (error) {
            output.replaceChildren(notice(error.message, true));
        }
        return stack(tabs,
            customer ? inline(actionLink("Tạo yêu cầu gửi", "outbound-form.html")) : null,
            panel("Bộ lọc", search), output);
    });
}
