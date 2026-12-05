import {api, post, put} from "../api.js";
import {
    actionLink, fields, form, href, idParam, inboundRoles, input, mount, numberValue,
    optionRows, panel, qty, records, select, skuText, stack, textValue
} from "../components/ui.js";
import {amountField, optionalText, positiveAmount, requiredText} from "../components/editor.js";

mount("Lập phiếu nhập", inboundRoles, async () => {
    const id = idParam();
    const [products, suppliers, existing] = await Promise.all([
        api("/products"), api("/suppliers/options"), id ? api("/inbound-orders/" + id) : null,
    ]);
    if (existing && existing.status !== "DRAFT") {
        return panel(null, actionLink("Mở phiếu", "inbound-detail.html", {id}));
    }
    const activeProducts = products.filter(product => product.active);
    const lines = records((key, line) => [
        select("SKU", "product-" + key, optionRows(activeProducts, product => skuText(product)
            + " · " + product.storageCondition), line.productId),
        input("Số lượng dự kiến", "qty-" + key, {...positiveAmount, value: line.qtyOrdered}),
        input("Đơn giá nhập", "cost-" + key, {...amountField, value: line.unitCost}),
    ], existing?.items, (element, key) => ({
        productId: numberValue(element, "product-" + key),
        qtyOrdered: numberValue(element, "qty-" + key),
        unitCost: numberValue(element, "cost-" + key),
    }));
    return panel(existing ? "Sửa phiếu " + existing.orderNo : "Chứng từ giao đến kho",
        form(stack(fields(
                select("Nhà cung cấp", "supplierId",
                    optionRows(suppliers.filter(row => row.active), row => row.name), existing?.supplierId),
                input("Ngày giờ dự kiến", "expectedAt", {
                    type: "datetime-local",
                    value: existing?.expectedAt?.slice(0, 16)
                })),
            lines.element), existing ? "Lưu phiếu nháp" : "Tạo phiếu nháp", async element => {
            const data = {
                supplierId: numberValue(element, "supplierId"), expectedAt: textValue(element, "expectedAt"),
                items: lines.data(element),
            };
            const saved = id ? await put("/inbound-orders/" + id, data) : await post("/inbound-orders", data);
            location.assign(href("inbound-detail.html", {id: saved.id}));
        }));
});
