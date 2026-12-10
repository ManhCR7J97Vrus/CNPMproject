import {api} from "../api.js";
import {
    actionLink,
    badge,
    dateTime,
    details,
    idParam,
    inline,
    label,
    link,
    mount,
    panel,
    stack,
    table
} from "../components/ui.js";

mount(account => account.role === "DRIVER" ? "Chuyến của tôi" : "Chuyến vận chuyển", ["STAFF", "MANAGER", "DRIVER"],
    async account => {
        const id = idParam();
        if (id) {
            const shipment = await api("/shipments/" + id);
            return panel("Chuyến #" + shipment.id, stack(
                inline(badge(shipment.status), account.role === "DRIVER" ? null
                    : actionLink("Mở đơn xuất", "outbound-detail.html", {id: shipment.outboundOrderId})),
                details([
                    ["Đơn xuất", shipment.outboundOrderId], ["Đơn vị vận chuyển", shipment.carrierName],
                    ["Tài xế", shipment.driverName], ["Điện thoại", shipment.driverPhone],
                    ["Mã vận đơn", shipment.trackingNo], ["Người nhận", shipment.receiverName],
                    ["Bàn giao lúc", dateTime(shipment.dispatchedAt)], ["Giao lúc", dateTime(shipment.deliveredAt)],
                ])));
        }

        const list = await api(account.role === "DRIVER" ? "/shipments/mine" : "/shipments");
        return panel("Chuyến vận chuyển", table([
            ["Đơn xuất", row => account.role === "DRIVER" ? "#" + row.outboundOrderId
                : link("#" + row.outboundOrderId, "outbound-detail.html", {id: row.outboundOrderId})],
            ["Đơn vị", "carrierName"], ["Tài xế", "driverName"], ["Điện thoại", "driverPhone"],
            ["Mã vận đơn", "trackingNo"], ["Bàn giao lúc", row => dateTime(row.dispatchedAt)],
            ["Trạng thái", row => link(label(row.status), "my-shipments.html", {id: row.id})],
        ], list, "Chưa có chuyến được phân công cho tài khoản này."));
    });
