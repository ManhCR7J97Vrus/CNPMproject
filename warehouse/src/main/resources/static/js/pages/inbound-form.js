import {api, post, put} from "../api.js";
import {
    actionLink, fields, form, h, href, idParam, inboundRoles, input, localDate, mount, numberValue,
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
    let supplierId = existing?.supplierId;
    const productOptions = () => optionRows(activeProducts.filter(product => product.supplierIds.includes(Number(supplierId))),
        product => skuText(product) + " · " + product.storageCondition);
    const lines = records((key, line) => [
        select("SKU", "product-" + key, productOptions(), line.productId),
        input("Số lượng dự kiến", "qty-" + key, {...positiveAmount, value: line.qtyOrdered}),
        input("Đơn giá nhập", "cost-" + key, {...amountField, value: line.unitCost}),
    ], existing?.items, (element, key) => ({
        productId: numberValue(element, "product-" + key),
        qtyOrdered: numberValue(element, "qty-" + key),
        unitCost: numberValue(element, "cost-" + key),
    }));
    const supplierPicker = select("Nhà cung cấp", "supplierId",
        optionRows(suppliers.filter(row => row.active), row => row.name), supplierId);
    supplierPicker.querySelector("select").addEventListener("change", event => {
        supplierId = event.target.value;
        for (const control of lines.element.querySelectorAll('select[name^="product-"]')) {
            control.replaceChildren(h("option", {value: ""}, "Chọn…"),
                ...productOptions().map(([id, name]) => h("option", {value: id}, name)));
        }
    });
    return panel(existing ? "Sửa phiếu " + existing.orderNo : "Chứng từ giao đến kho",
        form(stack(fields(
                supplierPicker,
                input("Ngày giờ dự kiến", "expectedAt", {
                    type: "datetime-local",
                    min: localDate() + "T00:00",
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
