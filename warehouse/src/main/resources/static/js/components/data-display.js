import {h} from "../utils/dom.js";
import {dateTime, label} from "../utils/format.js";

export function details(entries) {
    return h("dl", {class: "details"}, entries.map(([name, value]) =>
        h("div", {}, h("dt", {}, name), h("dd", {}, value == null || value === "" ? "—" : value))));
}

export function table(columns, rows, empty = "Chưa có dữ liệu phù hợp.") {
    if (!rows.length) return h("p", {class: "muted", role: "status"}, empty);
    const head = h("tr", {}, columns.map(([title]) => h("th", {scope: "col"}, title)));
    const body = rows.map(row => h("tr", {}, columns.map(([, get]) => {
        const value = typeof get === "function" ? get(row) : row[get];
        return h("td", {}, value == null || value === "" ? "—" : value);
    })));
    return h("div", {class: "table-wrap"}, h("table", {}, h("thead", {}, head), h("tbody", {}, body)));
}

export function timeline(events, eventLabel = label) {
    if (!events?.length) return h("p", {class: "muted"}, "Chưa có mốc.");
    return h("ol", {class: "timeline"}, events.map(event => h("li", {},
        h("strong", {}, eventLabel(event.type ?? event.status)), " · ", dateTime(event.at),
        event.actor ? " · " + event.actor : null,
        event.note || event.response ? h("div", {}, event.note ?? event.response) : null,
        event.appointment ? h("div", {}, (event.previousAppointment ? dateTime(event.previousAppointment) + " → " : "")
            + dateTime(event.appointment)) : null)));
}
