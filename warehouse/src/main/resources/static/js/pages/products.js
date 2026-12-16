import {api, post, put} from "../api.js";
import {actionLink, fields, form, h, href, idParam, input, link, mount, panel, param, stack, table, textValue, warehouse} from "../components/ui.js";
import {editor, optionalText, requiredText, wholeAmount} from "../components/editor.js";

const storageConditions = ["AMBIENT", "COLD", "FROZEN", "HAZARDOUS"];

mount("Danh mục SKU", warehouse, async (account, refresh) => {
    const query = param("q") ?? "";
    // Server tìm bằng LIKE '%q%' trên SKU, tên và danh mục.
    const [rows, suppliers] = await Promise.all([api("/products", {query: {q: query}}), api("/suppliers")]);
    const search = form(fields(input("Tìm SKU, tên hoặc danh mục", "q", {value: query})), "Tìm hàng", element =>
        location.assign(href("products.html", {q: textValue(element, "q") ?? ""})));
    const manager = account.role === "MANAGER";
    const pickedId = idParam();
    const picked = pickedId ? rows.find(row => row.id === pickedId) ?? await api("/products/" + pickedId) : null;
    const itemFields = [
        ["skuCode", "Mã SKU", requiredText], ["name", "Tên hàng", requiredText],
        ["category", "Danh mục", optionalText], ["unit", "Đơn vị", requiredText],
        ["storageCondition", "Điều kiện bảo quản", {opts: storageConditions.map(value => [value, value])}],
        ["hasExpiry", "Theo dõi hạn dùng", {type: "checkbox"}],
        ["expiryAlertDays", "Cảnh báo trước hạn (ngày)", {...wholeAmount, required: true, value: 30}],
        ["minStock", "Tồn tối thiểu", {...wholeAmount, required: true, value: 0}],
        ["active", "Hoạt động", {type: "checkbox", value: true}],
        ["supplierIds", "Nhà cung cấp (giữ Ctrl để chọn nhiều)", {
            opts: suppliers.map(row => [row.id, row.name + (row.active ? "" : " · Ngừng hoạt động")]),
            multiple: true, size: 5, value: []
        }],
    ];
    return stack(
        panel("Danh mục SKU", search, table([
            ["Mã SKU", row => manager ? link(row.skuCode, "products.html", {id: row.id}) : row.skuCode],
            ["Hàng hóa", "name"], ["Danh mục", "category"], ["Đơn vị", "unit"],
            ["Bảo quản", "storageCondition"],
            ["Nhà cung cấp", row => suppliers.filter(source => row.supplierIds.includes(source.id)).map(source => source.name).join(", ")],
            ["Cảnh báo hạn", row => row.hasExpiry ? row.expiryAlertDays + " ngày" : "—"],
            ["Tồn tối thiểu", row => row.minStock], ["Trạng thái", row => row.active ? "Hoạt động" : "Ngừng"],
        ], rows), manager ? h("div", {class: "top-gap"}, actionLink("Thêm SKU", "products.html")) : null),
        manager ? editor(picked ? "Sửa " + picked.skuCode : "Thêm SKU", itemFields, picked ?? {}, async data => {
            if (picked) await put("/products/" + picked.id, data);
            else await post("/products", data);
            await refresh("Đã lưu SKU.");
        }) : null);
});
