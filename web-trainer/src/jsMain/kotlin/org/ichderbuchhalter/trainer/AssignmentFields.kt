package org.ichderbuchhalter.trainer

internal data class AssignmentOption(val id: String, val label: String)

/** Native labelled selects shared by classification and matching; scoring belongs to their editors. */
internal class AssignmentFields(
    items: List<AssignmentOption>,
    private val targets: List<AssignmentOption>,
    private val assignments: MutableMap<String, String>,
    private val placeholder: String,
    private val itemCss: String,
    private val changed: () -> Unit,
) {
    val root: dynamic = element("div")
    private val controls = mutableMapOf<String, dynamic>()

    init { items.forEach { root.appendChild(item(it)) } }

    fun markInvalid(ids: Set<String>) {
        controls.forEach { (id, field) -> field.setAttribute("aria-invalid", (id in ids).toString()) }
    }

    private fun item(item: AssignmentOption): dynamic {
        val label = element("label", css = itemCss)
        label.appendChild(element("span", item.label))
        val select = element("select")
        val empty = element("option", placeholder)
        empty.value = ""
        select.appendChild(empty)
        targets.forEach { target ->
            val option = element("option", target.label)
            option.value = target.id
            select.appendChild(option)
        }
        select.value = assignments[item.id] ?: ""
        select.addEventListener("change", { _: dynamic ->
            val value = select.value as String
            if (value.isEmpty()) assignments.remove(item.id) else assignments[item.id] = value
            controls.values.forEach { it.removeAttribute("aria-invalid") }
            changed()
        })
        controls[item.id] = select
        label.appendChild(select)
        return label
    }
}
