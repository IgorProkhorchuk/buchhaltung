package org.ichderbuchhalter.trainer

/** Read-only document data uses textContent, including labels and values that look like markup. */
internal class TrainingDocumentView(model: DocumentModel) {
    val root: dynamic = element("section", css = "training-document training-document-${model.template}")
    private val fields = mutableMapOf<String, dynamic>()

    init {
        val notice = element("h3", model.notice, "training-document-notice")
        notice.id = "document-notice-${js("crypto.randomUUID()") as String}"
        root.setAttribute("aria-labelledby", notice.id)
        root.appendChild(notice)
        val values = element("dl", css = "training-document-fields")
        model.fields.forEach { field ->
            val row = element("div", css = "training-document-field")
            row.id = "document-field-${js("crypto.randomUUID()") as String}"
            row.appendChild(element("dt", field.label))
            row.appendChild(element("dd", field.value))
            fields[field.id] = row
            values.appendChild(row)
        }
        root.appendChild(values)
    }

    fun descriptionIds(ids: List<String>): List<String> = ids.map { fields.getValue(it).id as String }

    fun clear() { fields.values.forEach { it.classList.remove("document-field-error") } }

    fun mark(ids: List<String>) { ids.forEach { fields.getValue(it).classList.add("document-field-error") } }
}
