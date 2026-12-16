import {api, post, put} from "../api.js";
import {actionLink, h, idParam, link, mount, panel, stack, table, warehouse} from "../components/ui.js";
import {editor, optionalText, requiredText, wholeAmount} from "../components/editor.js";

const storageConditions = ["AMBIENT", "COLD", "FROZEN", "HAZARDOUS"];

mount("Danh mục SKU", warehouse, async (account, refresh) => {
    const products = await api("/products");
    const manager = account.role === "MANAGER";
    const picked = products.find(row => row.id === idParam());
    const itemFields = [
        ["skuCode", "Mã SKU", requiredText], ["name", "Tên hàng", requiredText],
        ["category", "Danh mục", optionalText], ["unit", "Đơn vị", requiredText],
        ["storageCondition", "Điều kiện bảo quản", {opts: storageConditions.map(value => [value, value])}],
        ["hasExpiry", "Theo dõi hạn dùng", {type: "checkbox"}],
        ["expiryAlertDays", "Cảnh báo trước hạn (ngày)", {...wholeAmount, required: true, value: 30}],
        ["minStock", "Tồn tối thiểu", {...wholeAmount, required: true, value: 0}],
        ["active", "Hoạt động", {type: "checkbox", value: true}],
    ];
    return stack(
        panel("Danh mục SKU", table([
            ["Mã SKU", row => manager ? link(row.skuCode, "products.html", {id: row.id}) : row.skuCode],
            ["Hàng hóa", "name"], ["Danh mục", "category"], ["Đơn vị", "unit"],
            ["Bảo quản", "storageCondition"],
            ["Cảnh báo hạn", row => row.hasExpiry ? row.expiryAlertDays + " ngày" : "—"],
            ["Tồn tối thiểu", row => row.minStock], ["Trạng thái", row => row.active ? "Hoạt động" : "Ngừng"],
        ], products), manager ? h("div", {class: "top-gap"}, actionLink("Thêm SKU", "products.html")) : null),
        manager ? editor(picked ? "Sửa " + picked.skuCode : "Thêm SKU", itemFields, picked ?? {}, async data => {
            if (picked) await put("/products/" + picked.id, data);
            else await post("/products", data);
            await refresh("Đã lưu SKU.");
        }) : null);
});
