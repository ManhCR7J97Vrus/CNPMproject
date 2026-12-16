import {h} from "../utils/dom.js";
import {label} from "../utils/format.js";

export function badge(value) {
    const waiting = ["DRAFT", "RECEIVED", "NEW"];
    const blocked = ["CANCELLED", "REFUSED", "EXPIRED"];
    return h("span", {
        class: "status",
        "data-tone": blocked.includes(value) ? "blocked" : waiting.includes(value) ? "waiting" : null
    }, label(value));
}

export function notice(text, error = false) {
    return h("div", {class: "notice", "data-error": error ? "true" : null, role: error ? "alert" : "status"}, text);
}
