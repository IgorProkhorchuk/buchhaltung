package org.ichderbuchhalter.trainer

internal val document: dynamic get() = js("document")

internal fun element(tag: String, text: String? = null, css: String? = null): dynamic {
    val node = document.createElement(tag)
    if (text != null) node.textContent = text
    if (css != null) node.className = css
    return node
}

internal fun button(label: String, css: String? = null, action: () -> Unit): dynamic {
    val node = element("button", label, css)
    node.type = "button"
    node.addEventListener("click", { _: dynamic -> action() })
    return node
}

internal fun textInput(name: String, label: String, value: String, changed: (String) -> Unit): dynamic {
    val field = element("input")
    field.type = "text"
    field.name = name
    field.value = value
    field.autocomplete = "off"
    field.setAttribute("aria-label", label)
    field.addEventListener("input", { _: dynamic -> changed(field.value as String) })
    return field
}
