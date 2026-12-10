import {h} from "../utils/dom.js";
import {button} from "./button.js";
import {notice} from "./feedback.js";
import {fields, stack} from "./layout.js";

export function input(title, name, {type = "text", value, opts, ...attrs} = {}) {
    const control = opts ? h("select", {name, ...attrs}, opts.map(([key, option]) => h("option", {value: key}, option)))
        : type === "textarea" ? h("textarea", {name, ...attrs}) : h("input", {name, type, ...attrs});
    if (type === "checkbox") control.checked = Boolean(value);
    else if (attrs.multiple && Array.isArray(value)) {
        for (const option of control.options) option.selected = value.map(String).includes(option.value);
    } else if (value != null) control.value = String(value);
    return h("label", {class: type === "checkbox" ? "field field-check" : "field"},
        type === "checkbox" ? [control, h("span", {}, title)] : [h("span", {}, title), control]);
}

export function select(title, name, options, value = "", required = true, prompt = "Chọn…") {
    return input(title, name, {opts: [["", prompt], ...options], value, required});
}

export function textValue(form, key) {
    const raw = form.elements.namedItem(key)?.value;
    return raw?.trim() || null;
}

export function numberValue(form, key) {
    const value = textValue(form, key);
    return value === null ? null : Number(value);
}

export function checked(form, key) {
    return form.elements.namedItem(key)?.checked ?? false;
}

export function form(content, submitLabel, submit, extra = {}) {
    const feedback = h("div", {"aria-live": "polite"});
    const go = h("button", {type: "submit", class: extra.danger ? "danger-action" : null}, submitLabel);
    const element = h("form", {class: extra.className}, content, go, feedback);
    element.addEventListener("submit", async event => {
        event.preventDefault();
        go.disabled = true;
        feedback.replaceChildren();
        try {
            await submit(element);
        } catch (error) {
            feedback.replaceChildren(notice(error.message || "Không thực hiện được yêu cầu", true));
        } finally {
            go.disabled = false;
        }
    });
    return element;
}

export function records(specs, initial, makeRow) {
    let next = 0;
    const list = h("div", {class: "stack"});

    function add(value = {}) {
        const key = next++;
        const row = h("fieldset", {},
            h("legend", {}, "Dòng hàng"), fields(specs(key, value)));
        const remove = button("Bỏ dòng", () => {
            if (list.children.length > 1) row.remove();
        });
        remove.classList.add("top-gap");
        row.append(remove);
        row.dataset.key = key;
        list.append(row);
    }

    (initial?.length ? initial : [{}]).forEach(add);
    return {
        element: stack(list, button("Thêm dòng", () => add())),
        data: element => Array.from(list.children, child => makeRow(element, Number(child.dataset.key))),
    };
}
