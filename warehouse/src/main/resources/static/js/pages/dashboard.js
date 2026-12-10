import {api} from "../api.js";
import {actionLink, h, mount, panel, qty, table} from "../components/ui.js";

mount("Tổng quan", null, async account => {
    let cards;
    switch (account.role) {
        case "MANAGER": {
            const summary = await api("/dashboard/summary");
            cards = [panel("SKU", h("p", {}, summary.skuCount), actionLink("Danh mục", "products.html")), panel("Lô gần hết hạn", h("p", {}, summary.expiringBatchCount), actionLink("Cảnh báo", "reports.html")), panel("SKU dưới tồn tối thiểu", h("p", {}, summary.lowStockSkuCount), actionLink("Tra tồn", "reports.html#low-stock")), panel("Đơn chờ duyệt", h("p", {}, summary.pendingOrderCount), actionLink("Mở hàng chờ", "outbound-pending.html")), panel("Nhập / xuất · 7 ngày", table([["Ngày", "date"], ["Nhập", row => qty(row.inboundQty)], ["Xuất", row => qty(row.outboundQty)],], summary.movements)),];
            break;
        }
        case "STAFF": {
            const [stock, incoming, queue] = await Promise.all([api("/inventory/summary"), api("/inbound-orders"), api("/outbound-orders", {query: {status: "NEW"}}),]);
            cards = [panel("Tồn khả dụng", h("p", {}, qty(stock.qtyAvailable)), actionLink("Tra tồn", "inventory.html")), panel("Phiếu chờ xác nhận", h("p", {}, incoming.filter(row => row.status !== "CONFIRMED").length), actionLink("Mở nhập kho", "inbound-list.html")), panel("Đơn mới", h("p", {}, queue.length), actionLink("Mở hàng chờ", "outbound-pending.html")),];
            break;
        }
        case "CUSTOMER":
            cards = [panel("Gửi hàng", actionLink("Tạo yêu cầu gửi", "outbound-form.html")), panel("Theo dõi đơn", actionLink("Đơn của tôi", "outbound-list.html")),];
            break;
        case "DRIVER":
            cards = [panel("Vận chuyển", actionLink("Chuyến của tôi", "my-shipments.html"))];
            break;
        default:
            cards = [panel("Quản trị tài khoản", actionLink("Danh sách người dùng", "users.html"))];
    }
    return h("div", {class: "dashboard-grid"}, cards);
});
