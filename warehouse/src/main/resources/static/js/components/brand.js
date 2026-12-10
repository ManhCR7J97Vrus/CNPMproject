import {h} from "../utils/dom.js";

export function logo() {
    return h("span", {class: "brand-logo", "aria-hidden": "true"},
        h("span", {class: "brand-logo-roof"}),
        h("span", {class: "brand-logo-building"}),
        h("span", {class: "brand-logo-door"}),
        h("span", {class: "brand-logo-parcel"}));
}
