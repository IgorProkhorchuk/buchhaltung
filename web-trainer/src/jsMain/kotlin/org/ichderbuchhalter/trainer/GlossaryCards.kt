package org.ichderbuchhalter.trainer

/** Opens a native modal over the current lesson without remounting its exercise editors. */
internal class GlossaryCards {
    private var data: dynamic = null
    private var dialog: dynamic = null

    fun mount() {
        dialog?.close()
        val script = document.getElementById("glossary-model")
        data = if (script == null) null else JSON.parse<dynamic>(script.textContent as String)
    }

    fun open(id: String, origin: dynamic) {
        dialog?.close()
        val terms = data.terms
        val term = (0 until (terms.length as Int)).map { terms[it] }.first { it.id == id }
        val language = document.documentElement.lang as String
        val copy = glossaryText(language)
        val name = term.names[language] as String
        val original = term.original_term as String
        val title = if (name == original) name else "$name ($original)"
        val card = element("dialog", css = "glossary-card")
        val heading = element("div", css = "glossary-heading")
        val label = element("h2", title)
        label.id = "glossary-$id"
        card.setAttribute("aria-labelledby", label.id)
        val close = button(trainerText(language).close, "glossary-close") { card.close() }
        heading.appendChild(label)
        heading.appendChild(close)
        card.appendChild(heading)
        card.appendChild(element("p", "${copy.system}: ${data.track_id}", "glossary-system"))
        card.appendChild(element("p", term.definitions[language] as String))
        card.appendChild(element("h3", copy.example))
        card.appendChild(element("p", term.examples[language] as String))
        if (term.no_exact_equivalent == true) {
            val warning = element("aside", css = "glossary-warning")
            warning.appendChild(element("h3", copy.difference))
            warning.appendChild(element("p", term.difference_explanation[language] as String))
            card.appendChild(warning)
        }
        card.addEventListener("close", { _: dynamic ->
            card.remove()
            if (dialog === card) dialog = null
            origin.focus()
        })
        dialog = card
        document.body.appendChild(card)
        card.showModal()
        close.focus()
    }
}

private data class GlossaryText(val example: String, val difference: String, val system: String)

private fun glossaryText(language: String): GlossaryText = when (language) {
    "de" -> GlossaryText("Beispiel", "Achtung: Unterschiede zwischen den Systemen", "Rechnungslegung")
    "en" -> GlossaryText("Example", "Caution: differences between accounting systems", "Accounting system")
    else -> GlossaryText("Приклад", "Обережно: відмінність систем", "Система обліку")
}
