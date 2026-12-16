export const warehouse = ["STAFF", "MANAGER"];
export const inboundRoles = warehouse;
export const outboundRoles = [...warehouse, "CUSTOMER"];
export const shippingRoles = [...warehouse, "DRIVER"];

export const navigation = [
    ["dashboard.html", "Tổng quan", null],
    ["inventory.html", "Tồn kho", warehouse],
    ["inbound-list.html", "Nhập kho", inboundRoles],
    ["outbound-list.html", "Đơn xuất", outboundRoles],
    ["my-shipments.html", "Vận chuyển", shippingRoles],
    ["locations.html", "Vị trí kho", warehouse],
    ["transfer.html", "Chuyển ô", warehouse],
    ["products.html", "Hàng hóa", warehouse],
    ["suppliers.html", "Nhà cung cấp", warehouse],
    ["reports.html", "Báo cáo và cảnh báo", ["MANAGER"]],
    ["batch-trace.html", "Truy vết lô", ["MANAGER"]],
    ["users.html", "Tài khoản", ["ADMIN"]],
    ["profile.html", "Hồ sơ cá nhân", null],
];
