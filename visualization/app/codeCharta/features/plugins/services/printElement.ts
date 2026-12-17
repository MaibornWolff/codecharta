const PRINTING_CLASS = "cc-printing-plugin"
const PRINT_TARGET_CLASS = "cc-plugin-print-target"

/** Hides everything but `element` from the printout, through the print rules in app.scss. */
export function printElement(element: HTMLElement): void {
    document.body.classList.add(PRINTING_CLASS)
    element.classList.add(PRINT_TARGET_CLASS)
    const cleanUp = () => {
        document.body.classList.remove(PRINTING_CLASS)
        element.classList.remove(PRINT_TARGET_CLASS)
    }
    window.addEventListener("afterprint", cleanUp, { once: true })
    window.print()
}
