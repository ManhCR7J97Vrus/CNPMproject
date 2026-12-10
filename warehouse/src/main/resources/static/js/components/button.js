import {h} from "../utils/dom.js";
import {href} from "../utils/routes.js";

export function link(text, page, query) {
    return h("a", {href: href(page, query)}, text);
}

export function actionLink(text, page, query) {
    return h("a", {href: href(page, query), class: "button secondary"}, text);
}

export function button(text, onClick, kind = "secondary") {
    return h("button", {type: "button", class: kind, onClick}, text);
}
