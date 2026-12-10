export function href(page, query = {}) {
    const search = new URLSearchParams(query).toString();
    return "/pages/" + page + (search ? "?" + search : "");
}

export function param(name) {
    return new URLSearchParams(location.search).get(name);
}

export function idParam(name = "id") {
    const raw = param(name);
    const result = Number(raw);
    return Number.isSafeInteger(result) && result > 0 ? result : null;
}
