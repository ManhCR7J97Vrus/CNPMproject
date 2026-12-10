import {h} from "../utils/dom.js";

export function panel(title, ...content) {
    return h("section", {class: "panel"}, title ? h("h2", {}, title) : null, content);
}

export function stack(...content) {
    return h("div", {class: "stack"}, content);
}

export function inline(...content) {
    return h("div", {class: "inline"}, content);
}

export function fields(...content) {
    return h("div", {class: "fields"}, content);
}
