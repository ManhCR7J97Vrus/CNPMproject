import {api, post, put} from "../api.js";
import {actionLink, fields, form, h, href, idParam, input, link, mount, panel, param, stack, table, textValue, warehouse} from "../components/ui.js";
import {editor, optionalText, requiredText} from "../components/editor.js";

mount("Nhà cung cấp", warehouse, async (account, refresh) => {
    const query = param("q") ?? "";
    // Server tìm bằng LIKE '%q%' trên mã, tên và số liên hệ.
    const rows = await api("/suppliers", {query: {q: query}});
    const search = form(fields(input("Tìm mã, tên hoặc số liên hệ", "q", {value: query})), "Tìm nhà cung cấp", element =>
        location.assign(href("suppliers.html", {q: textValue(element, "q") ?? ""})));
    const manager = account.role === "MANAGER";
    const selectedId = idParam();
    const selected = selectedId ? rows.find(row => row.id === selectedId) ?? await api("/suppliers/" + selectedId) : null;
    const specs = [
        ["name", "Tên", requiredText],
        ["phone", "Số liên hệ", optionalText], ["address", "Địa chỉ", optionalText],
        ["licenseNo", "Giấy phép", optionalText], ["active", "Hoạt động", {type: "checkbox", value: true}],
    ];
    return stack(
        panel("Danh mục nhà cung cấp", search, table([
            ["Mã", row => manager ? link(row.code, "suppliers.html", {id: row.id}) : row.code],
            ["Nhà cung cấp", "name"], ["Liên hệ", "phone"], ["Địa chỉ", "address"], ["Giấy phép", "licenseNo"],
            ["Trạng thái", row => row.active ? "Hoạt động" : "Ngừng hoạt động"],
        ], rows), selected ? h("div", {class: "top-gap"}, actionLink("Thêm nhà cung cấp", "suppliers.html")) : null),
        manager ? editor(selected ? "Sửa " + selected.code : "Thêm nhà cung cấp", specs, selected ?? {}, async data => {
            if (selected) await put("/suppliers/" + selected.id, data);
            else await post("/suppliers", data);
            await refresh("Đã lưu nhà cung cấp.");
        }) : null);
});
