import {api, post} from "../api.js";
import {
    actionLink,
    choices,
    fields,
    form,
    h,
    href,
    idParam,
    input,
    localDate,
    mount,
    numberValue,
    select,
    stack,
    textValue,
    warehouse,
    panel
} from "../components/ui.js";
import {amountField, optionalText} from "../components/editor.js";
import {batchField, inboundDetails, placementPicker} from "../components/inbound.js";

mount("Đối chiếu hàng thực nhận", warehouse, async () => {
    const id = idParam();
    if (!id) return actionLink("Chọn phiếu nhập", "inbound-list.html");
    const [order, locations] = await Promise.all([api("/inbound-orders/" + id), api("/locations")]);
    if (!["DRAFT", "RECEIVED"].includes(order.status)) return actionLink("Mở phiếu", "inbound-detail.html", {id});
    const lines = order.items.map(line => h("fieldset", {}, h("legend", {},
        line.skuCode + " · Đặt " + line.qtyOrdered + " · " + [line.category, line.perishable && "Dễ hư hỏng", line.storageCondition]
            .filter(Boolean).join(" / ")), fields(
        input("Số thực giao", "received-" + line.id, {
            ...amountField,
            required: true,
            value: line.qtyReceived ?? line.qtyOrdered
        }),
        input("Đơn giá", "cost-" + line.id, {...amountField, value: line.unitCost}),
        select("Tình trạng", "condition-" + line.id, choices(["GOOD", "DAMAGED", "SUSPECT"]), line.itemCondition ?? "GOOD"),
        batchField(line, false, false),
        input("Ngày sản xuất", "mfg-" + line.id, {type: "date", value: line.mfgDate}),
        input("Hạn dùng" + (line.hasExpiry ? " (SKU có hạn)" : ""), "expiry-" + line.id, {
            type: "date",
            value: line.expiryDate
        }),
        placementPicker(line, locations, {suggestions: true, required: false}),
        input("Lý do chênh lệch / đổi phân loại", "reason-" + line.id, optionalText))));
    return panel("Đối chiếu " + order.orderNo, stack(inboundDetails(order), form(lines, "Gửi quản lý xác nhận", async element => {
        const items = order.items.map(line => ({
            inboundItemId: line.id,
            locationId: numberValue(element, "location-" + line.id),
            qtyReceived: numberValue(element, "received-" + line.id),
            unitCost: numberValue(element, "cost-" + line.id),
            itemCondition: textValue(element, "condition-" + line.id),
            batchNo: textValue(element, "batch-" + line.id),
            mfgDate: textValue(element, "mfg-" + line.id),
            expiryDate: textValue(element, "expiry-" + line.id),
            discrepancyReason: textValue(element, "reason-" + line.id),
        }));
        const expired = items.find(line => line.qtyReceived > 0 && line.itemCondition === "GOOD"
            && line.expiryDate && line.expiryDate < localDate());
        if (expired) throw new Error("Hàng đã hết hạn không được ghi nhận Đạt. Kiểm tra hạn dùng và phân loại lại tình trạng hàng.");
        await post("/inbound-orders/" + id + "/receive", {items});
        location.assign(href("inbound-detail.html", {id}));
    })));
});
