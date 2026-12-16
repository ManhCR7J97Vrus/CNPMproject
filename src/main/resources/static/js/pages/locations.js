import {api, post, put} from "../api.js";
import {actionLink, h, idParam, link, mount, panel, stack, table, warehouse} from "../components/ui.js";
import {editor, requiredText} from "../components/editor.js";

const storageConditions = ["AMBIENT", "COLD", "FROZEN", "HAZARDOUS"];

mount("Ô lưu trữ", warehouse, async (account, refresh) => {
    const locations = await api("/locations");
    const manager = account.role === "MANAGER";
    const picked = locations.find(row => row.id === idParam());
    const specs = [
        ["warehouseName", "Kho", requiredText], ["zoneName", "Khu", requiredText],
        ["code", "Mã ô", requiredText],
        ["storageCondition", "Điều kiện bảo quản", {opts: storageConditions.map(value => [value, value])}],
        ["active", "Hoạt động", {type: "checkbox", value: true}],
        ["locked", "Khóa ô", {type: "checkbox"}],
    ];
    return stack(
        panel("Địa chỉ lưu trữ", table([
            ["Kho", "warehouseName"], ["Khu", "zoneName"],
            ["Ô", row => manager ? link(row.code, "locations.html", {id: row.id}) : row.code],
            ["Bảo quản", "storageCondition"],
            ["Trạng thái", row => row.locked ? "Khóa" : row.active ? "Mở" : "Ngừng hoạt động"],
        ], locations), manager ? h("div", {class: "top-gap"}, actionLink("Thêm ô mới", "locations.html")) : null),
        manager ? editor(picked ? "Sửa ô " + picked.code : "Thêm ô", specs, picked ?? {}, async data => {
            if (picked) await put("/locations/" + picked.id, data);
            else await post("/locations", data);
            await refresh("Đã lưu ô kho.");
        }) : null);
});
