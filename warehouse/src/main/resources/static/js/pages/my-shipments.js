import {api, post} from "../api.js";
import {
    actionLink,
    badge,
    dateTime,
    details,
    form,
    idParam,
    inline,
    label,
    link,
    mount,
    panel,
    stack,
    table
} from "../components/ui.js";

// Chuyến đã bàn giao cho ĐVVC nhưng chưa có thời điểm giao khách thì đang trên đường.
function tripState(shipment) {
    if (shipment.status === "HANDED_OVER") return shipment.deliveredAt ? "Đã giao khách" : "Đang giao";
    return label(shipment.status);
}

mount(account => account.role === "DRIVER" ? "Chuyến của tôi" : "Chuyến vận chuyển", ["STAFF", "MANAGER", "DRIVER"],
    async (account, refresh) => {
        const driver = account.role === "DRIVER";
        const id = idParam();
        if (id) {
            const shipment = await api("/shipments/" + id);
            const awaiting = shipment.status === "HANDED_OVER" && !shipment.deliveredAt;
            // Tài xế tự báo chuyến của mình. Kho chỉ ghi thay khi chuyến không gắn tài xế (ĐVVC bên ngoài).
            const canReport = awaiting && (driver || !shipment.driverName);
            const report = canReport ? panel("Báo giao thành công", form(null,
                driver ? "Tôi đã giao hàng cho khách" : "Ghi nhận ĐVVC đã giao khách", async () => {
                    if (!confirm("Xác nhận hàng đã tới tay khách?")) return;
                    await post("/shipments/" + id + "/delivered");
                    await refresh("Đã ghi nhận giao thành công.");
                })) : null;
            return stack(panel("Chuyến #" + shipment.id, stack(
                inline(badge(shipment.status), driver ? null
                    : actionLink("Mở đơn xuất", "outbound-detail.html", {id: shipment.outboundOrderId})),
                details([
                    ["Tình trạng", tripState(shipment)],
                    ["Đơn xuất", shipment.outboundOrderId], ["Đơn vị vận chuyển", shipment.carrierName],
                    ["Tài xế", shipment.driverName], ["Điện thoại", shipment.driverPhone],
                    ["Mã vận đơn", shipment.trackingNo], ["Người nhận phía ĐVVC", shipment.receiverName],
                    ["Bàn giao ĐVVC lúc", dateTime(shipment.dispatchedAt)], ["Giao khách lúc", dateTime(shipment.deliveredAt)],
                ]))), report);
        }

        const list = await api(driver ? "/shipments/mine" : "/shipments");
        return panel("Chuyến vận chuyển", table([
            ["Đơn xuất", row => driver ? "#" + row.outboundOrderId
                : link("#" + row.outboundOrderId, "outbound-detail.html", {id: row.outboundOrderId})],
            ["Đơn vị", "carrierName"], ["Tài xế", "driverName"], ["Điện thoại", "driverPhone"],
            ["Mã vận đơn", "trackingNo"], ["Bàn giao lúc", row => dateTime(row.dispatchedAt)],
            ["Giao khách lúc", row => dateTime(row.deliveredAt)],
            ["Trạng thái", row => link(tripState(row), "my-shipments.html", {id: row.id})],
        ], list, "Chưa có chuyến được phân công cho tài khoản này."));
    });
