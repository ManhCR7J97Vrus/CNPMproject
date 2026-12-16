export function h(tag, attributes = {}, ...children) {
    const element = document.createElement(tag);
    for (const [key, value] of Object.entries(attributes)) {
        if (value == null || value === false) continue;
        if (key === "onClick") element.addEventListener("click", value);
        else element.setAttribute(key, value === true ? "" : String(value));
    }
    for (const child of children.flat(Infinity)) {
        if (child != null && child !== false) element.append(child instanceof Node ? child : String(child));
    }
    return element;
}
