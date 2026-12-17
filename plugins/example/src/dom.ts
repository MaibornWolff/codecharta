export function node<T extends keyof HTMLElementTagNameMap>(
    tag: T,
    properties: Record<string, string> = {},
    ...children: (Node | string)[]
) {
    const created = Object.assign(document.createElement(tag), properties)
    created.append(...children)
    return created
}
