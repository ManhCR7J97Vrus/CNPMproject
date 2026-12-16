import {api} from "../api.js";
import {
    button,
    fields,
    form,
    input,
    link,
    localDate,
    mount,
    panel,
    qty,
    stack,
    table,
    textValue
} from "../components/ui.js";
import {session} from "../auth.js";
import {API_BASE_URL} from "../config.js";

mount("Báo cáo và cảnh báo", ["MANAGER"], async () => {
    const [alerts, lowStock] = await Promise.all([api("/batches/alerts"), api("/alerts/low-stock")]);
    const today = alerts.asOf || localDate();
    const output = panel(null);
    let currentQuery;
    const alertColumns = [
        ["SKU", "skuCode"], ["Lô", row => link(row.batchNo, "batch-trace.html", {batchId: row.id})],
        ["Hàng hóa", "productName"], ["Hạn dùng", "expiryDate"],
    ];

    async function load(query) {
        currentQuery = query;
        const report = await api("/reports/stock-summary", {query});
        output.replaceChildren(table([
            ["SKU", "skuCode"], ["Tồn đầu", row => qty(row.openingQty)], ["Nhập và hoàn", row => qty(row.inboundQty)],
            ["Xuất", row => qty(row.outboundQty)], ["Điều chỉnh ròng", row => qty(row.netAdjustment)], ["Tồn cuối", row => qty(row.closingQty)],
        ], report));
    }

    const initial = {from: today.slice(0, 7) + "-01", to: today};
    const search = form(fields(input("Từ ngày", "from", {type: "date", value: initial.from, required: true}),
        input("Đến ngày", "to", {type: "date", value: initial.to, required: true}),
        input("Kho", "warehouseName"), input("SKU", "sku")), "Lập báo cáo", element =>
        load(Object.fromEntries(["from", "to", "warehouseName", "sku"].map(key => [key, textValue(element, key)]))));
    const exportCsv = button("Tải CSV UTF-8", async () => {
        const url = new URL(API_BASE_URL + "/reports/stock-summary", location.origin);
        for (const [key, value] of Object.entries(currentQuery ?? {})) {
            if (value !== "" && value != null) url.searchParams.set(key, value);
        }
        url.searchParams.set("format", "csv");
        const token = session()?.accessToken;
        const response = await fetch(url, {headers: {Authorization: "Bearer " + token, Accept: "text/csv"}});
        if (!response.ok) throw new Error("Không tải được CSV (HTTP " + response.status + ")");
        const fileUrl = URL.createObjectURL(await response.blob());
        const anchor = document.createElement("a");
        anchor.href = fileUrl;
        anchor.download = "stock-summary.csv";
        anchor.click();
        URL.revokeObjectURL(fileUrl);
    });
    await load(initial);
    const lowStockPanel = panel("SKU dưới tồn tối thiểu", table([
        ["SKU", "skuCode"], ["Hàng hóa", "productName"], ["Tồn khả dụng", row => qty(row.qtyAvailable)],
        ["Tồn tối thiểu", row => qty(row.minStock)],
    ], lowStock));
    lowStockPanel.id = "low-stock";
    if (location.hash === "#low-stock") requestAnimationFrame(() => lowStockPanel.scrollIntoView());
    return stack(panel("Nhập xuất tồn theo kỳ", stack(search, exportCsv)), output,
        lowStockPanel,
        panel("Đã hết hạn · " + today, table(alertColumns, alerts.expired)),
        panel("Sắp hết hạn · " + today, table(alertColumns, alerts.expiring)));
});
