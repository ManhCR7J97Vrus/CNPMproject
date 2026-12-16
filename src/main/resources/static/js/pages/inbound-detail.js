import {api, post} from "../api.js";
import {
    actionLink, badge, fields, form, h, idParam, inboundRoles, inline, mount, numberValue, panel,
    qty, stack, textValue
} from "../components/ui.js";
import {batchField, inboundDetails, inboundLines, placementPicker} from "../components/inbound.js";

mount("Chi tiết phiếu nhập", inboundRoles, async (account, refresh) => {
    const id = idParam();
    if (!id) return actionLink("Chọn phiếu nhập", "inbound-list.html");
    const order = await api("/inbound-orders/" + id);
    const internal = true;
    const editable = ["DRAFT", "RECEIVED"].includes(order.status);
    const manager = account.role === "MANAGER";
    const placements = order.status === "RECEIVED" && internal;
    const locations = placements ? await api("/locations") : [];
    const actions = [
        order.status === "DRAFT" ? actionLink("Sửa phiếu", "inbound-form.html", {id}) : null,
        editable && internal ? actionLink("Đối chiếu hàng thực nhận", "inbound-receive.html", {id}) : null,
    ];
    return stack(
        panel(null, stack(inline(badge(order.status), actions), inboundDetails(order))),
        panel("Dòng hàng", inboundLines(order, internal)),
        manager && placements ? placementForm(order, locations, refresh) : null);
});

function placementForm(order, locations, refresh) {
    const accepted = order.items.filter(line => line.qtyReceived > 0);
    const controls = accepted.map(line => h("fieldset", {}, h("legend", {}, line.skuCode + " · " + qty(line.qtyReceived)), fields(
        batchField(line, false),
        placementPicker(line, locations, {suggestions: true}),
    )));
    return panel("Xác nhận nhập kho", form(controls, "Xác nhận và ghi tồn", async element => {
        const items = accepted.map(line => ({
            inboundItemId: line.id, locationId: numberValue(element, "location-" + line.id),
            batchNo: textValue(element, "batch-" + line.id)
        }));
        await post("/inbound-orders/" + order.id + "/confirm", {items});
        await refresh("Đã xác nhận nhập kho và ghi tồn.");
    }));
}
