import {api, post} from "../api.js";
import {
    actionLink, badge, checked, dateTime, details, fields, form, h, idParam, inline, input, label,
    locationText, mount, notice, numberValue, optionRows, outboundRoles, panel, qty, select, stack,
    table, textValue
} from "../components/ui.js";
import {optionalText, positiveAmount, positiveWhole, requiredText} from "../components/editor.js";
import {outboundPages} from "../outbound-statuses.js";

const stockColumns = [
    ["SKU", "skuCode"], ["Lô", "batchNo"], ["Ô", "location"],
    ["Cần lấy", row => qty(row.qtyRequested)], ["Đã lấy", row => qty(row.qtyPicked)],
];

mount("Chi tiết đơn xuất", outboundRoles, async (account, refresh) => {
    const id = idParam();
    if (!id) return actionLink("Chọn đơn xuất", "outbound-list.html");
    const path = "/outbound-orders/" + id;
    const order = await api(path);
    const customer = account.role === "CUSTOMER";
    const manager = account.role === "MANAGER";
    const sent = order.status === "HANDED_OVER";
    const active = !sent && order.status !== "CANCELLED";
    const requestOpen = ["NEW", "APPROVED", "PICKING", "PACKED"].includes(order.status);
    const listPage = outboundPages.find(page => page.status === order.status)?.page ?? "outbound-list.html";
    const header = panel(order.orderNo, stack(inline(badge(order.status), actionLink("Về danh sách", listPage)),
        details([
            ["Khách hàng", order.customerName], ["Địa chỉ giao", order.shippingAddress],
            ["Dịch vụ", label(order.priority)], ["Hạn giao", dateTime(order.deliveryDeadline)],
            ["Tạo lúc", dateTime(order.createdAt)],
            ["Lý do hủy", order.cancelReason],
        ].filter(([, value]) => value != null && value !== "—"))));
    const demand = panel("Hàng trong đơn", table([
        ["SKU", "skuCode"], ["Tên hàng", "productName"], ["Yêu cầu", row => qty(row.qtyRequested)], ["Bảo quản", "storageCondition"],
    ], order.items));
    const actions = [];
    if (!customer && order.status === "NEW") actions.push(suggest(path, manager, refresh));
    if (!customer && order.allocations.length) actions.push(panel("Danh sách soạn hàng", table(stockColumns, order.allocations)));
    if (!customer && ["APPROVED", "PICKING"].includes(order.status)) actions.push(await pick(path, order, refresh));
    if (manager && ["APPROVED", "PICKING"].includes(order.status)) actions.push(reallocate(path, refresh));
    if (!customer && order.status === "PICKING" && order.allocations.every(row => row.qtyPicked === row.qtyRequested)) {
        actions.push(panel("Đóng gói", form(null, "Xác nhận đóng gói", async () => {
            await post(path + "/pack", {});
            await refresh("Đã đóng gói đơn.");
        })));
    }
    if (!customer && order.status === "PACKED") actions.push(await dispatch(path, order, sent, manager, refresh));
    if (manager && active) actions.push(cancel(path, order, refresh));
    if (customer && order.status === "NEW") actions.push(cancel(path, order, refresh, true));
    return stack(header, demand, actions);
});

function suggest(path, manager, refresh) {
    const preview = h("div", {"aria-live": "polite"});
    const show = form(null, "Xem đề xuất FIFO / FEFO", async () => {
        const plan = await api(path + "/suggestions");
        preview.replaceChildren(stack(table(stockColumns, plan.allocations),
            plan.shortages.length ? notice(plan.shortages.map(row => row.skuCode + " thiếu " + qty(row.missing)).join(" · "), true) : null));
    });
    const approve = manager ? form(null, "Duyệt và giữ tồn", async () => {
        await post(path + "/approve");
        await refresh("Đã duyệt và giữ hàng theo đơn.");
    }) : null;
    return panel("Cấp phát hàng", stack(show, preview, approve));
}

async function pick(path, order, refresh) {
    const [batches, locations] = await Promise.all([api("/batches"), api("/locations")]);
    const pending = order.allocations.filter(row => row.qtyPicked < row.qtyRequested);
    return panel("Xác nhận số lấy thực tế", stack(pending.map(row => h("fieldset", {},
        h("legend", {}, row.skuCode + " · " + row.batchNo + " · " + row.location + " · còn " + qty(row.qtyRequested - row.qtyPicked)),
        form(fields(
            select("Lô thực lấy", "batchId", optionRows(batches.filter(batch => batch.productId === row.productId), batch => batch.batchNo), row.batchId),
            select("Ô thực lấy", "locationId", optionRows(locations, locationText), row.locationId),
            input("Lượng lấy lần này", "qtyPicked", positiveAmount)), "Ghi số lấy", async element => {
            await post(path + "/pick", {
                items: [{
                    outboundItemId: row.itemId, inventoryId: row.inventoryId,
                    batchId: numberValue(element, "batchId"), locationId: numberValue(element, "locationId"),
                    qtyPicked: numberValue(element, "qtyPicked")
                }]
            });
            await refresh("Đã ghi số lấy.");
        })))));
}

function reallocate(path, refresh) {
    return panel("Đổi lô đã giữ", form(input("Đã trả phần vừa lấy về ô, nếu có", "returned", {type: "checkbox"}),
        "Phân bổ lại", async element => {
            await api(path + "/reallocate", {method: "POST", query: {returnedToStorage: checked(element, "returned")}});
            await refresh("Đã cập nhật phân bổ.");
        }));
}

async function dispatch(path, order, sent, manager, refresh) {
    const shipment = order.shipmentId ? await api("/shipments/" + order.shipmentId) : null;
    const status = sent ? "Đã bàn giao" : shipment ? label(shipment.status) : "Chưa phân công";
    let next;
    if (manager && !shipment) {
        const [drivers, carriers] = await Promise.all([api("/shipments/drivers"), api("/shipments/carriers")]);
        const driverField = select("Tài xế nội bộ (không bắt buộc)", "driverUserId",
            optionRows(drivers, row => row.fullName + " · " + (row.phone || row.username)), "", false, "Không gán tài xế");
        next = form(fields(
            select("Đơn vị vận chuyển", "carrierCode", carriers.map(row => [row.code, row.name])),
            driverField,
            input("Mã vận đơn (tự đề xuất, có thể sửa)", "trackingNo", optionalText)), "Phân công chuyến", async element => {
            await post("/shipments", {
                outboundOrderId: order.id, carrierCode: textValue(element, "carrierCode"),
                driverUserId: numberValue(element, "driverUserId"), trackingNo: textValue(element, "trackingNo")
            });
            await refresh("Đã tạo chuyến và ghi thông tin phân công.");
        });
        const carrierControl = next.elements.namedItem("carrierCode");
        const tracking = next.elements.namedItem("trackingNo");
        let suggested = null;
        carrierControl.addEventListener("change", async () => {
            // Chỉ tài xế của đội xe nội bộ mới có tài khoản để tự báo giao.
            driverField.hidden = carrierControl.value !== "NOIBO";
            if (driverField.hidden) next.elements.namedItem("driverUserId").value = "";
            if (!carrierControl.value) return;
            // Không ghi đè mã người dùng đã tự sửa.
            if (tracking.value && tracking.value !== suggested) return;
            try {
                const suggestion = await api("/shipments/tracking-suggestion", {query: {carrier: carrierControl.value}});
                suggested = suggestion.trackingNo;
                tracking.value = suggested;
            } catch {
                suggested = null;
            }
        });
        driverField.hidden = true;
    } else if (order.status === "PACKED" && shipment?.status === "ASSIGNED") {
        next = form(fields(input("Người nhận hàng phía đơn vị vận chuyển", "receiverName", requiredText)),
            "Bàn giao cho đơn vị vận chuyển", async element => {
                await post(path + "/handover", {receiverName: textValue(element, "receiverName")});
                await refresh("Đã bàn giao cho đơn vị vận chuyển và ghi sổ kho. Chờ báo giao thành công.");
            });
    }
    return panel("Bàn giao", stack(details([
        ["Trạng thái chuyến", status], ["Đơn vị vận chuyển", shipment?.carrierName],
        ["Tài xế", shipment?.driverName], ["Điện thoại", shipment?.driverPhone],
        ["Mã vận đơn", shipment?.trackingNo], ["Bàn giao lúc", dateTime(shipment?.dispatchedAt)],
        ["Giao khách lúc", dateTime(shipment?.deliveredAt)],
    ]), shipment ? actionLink("Mở chuyến", "my-shipments.html", {id: shipment.id}) : null, next));
}

function cancel(path, order, refresh, byCustomer = false) {
    return panel("Hủy đơn", form(input("Lý do", "reason", {...requiredText, value: order.cancelReason}),
        "Hủy đơn", async element => {
            if (!confirm("Hủy đơn " + order.orderNo + "? Thao tác này không hoàn tác được.")) return;
            await post(path + "/cancel", {reason: textValue(element, "reason")});
            await refresh(byCustomer ? "Đã hủy đơn." : "Đã hủy đơn và trả số giữ.");
        }, {danger: true}));
}
