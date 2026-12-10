export const statuses = {
    DRAFT: "Nháp", RECEIVED: "Đã nhận, chờ xác nhận", CONFIRMED: "Đã xác nhận nhập",
    NEW: "Chờ duyệt", APPROVED: "Đã duyệt", PICKING: "Đang lấy hàng", PACKED: "Đã đóng gói",
    HANDED_OVER: "Đã bàn giao", CANCELLED: "Đã hủy", ASSIGNED: "Đã phân công", LATE: "Nhận trễ", REFUSED: "Không nhận",
    EXPRESS: "Nhanh", STANDARD: "Tiêu chuẩn", OK: "Đạt", GOOD: "Đạt", DAMAGED: "Hỏng", SUSPECT: "Nghi vấn",
    QUARANTINE: "Cách ly", EXPIRED: "Hết hạn", IN: "Nhập", OUT: "Xuất", ADJUST: "Điều chỉnh",
    RESERVE: "Giữ chỗ", RELEASE: "Trả giữ chỗ", TRANSFER: "Chuyển ô",
    MISSING_ITEMS: "Thiếu hàng", DAMAGED_ITEMS: "Hàng hỏng", DELIVERY: "Giao nhận", OTHER: "Khác",
};

const numeral = new Intl.NumberFormat("vi-VN", {maximumFractionDigits: 3});
export const qty = value => value == null ? "—" : numeral.format(value);
export const dateTime = value => value ? String(value).replace("T", " ").slice(0, 16) : "—";
export const label = value => statuses[value] ?? value ?? "—";
export const choices = values => values.map(value => [value, label(value)]);
export const locationText = location => [location.warehouseName, location.zoneName, location.rackCode, location.code]
    .filter(Boolean).join(" / ");
export const skuText = product => product.skuCode + " · " + product.name;
export const optionRows = (rows, name) => rows.map(row => [row.id, name(row)]);

export function localDate() {
    const now = new Date();
    return [now.getFullYear(), now.getMonth() + 1, now.getDate()].map(value => String(value).padStart(2, "0")).join("-");
}
