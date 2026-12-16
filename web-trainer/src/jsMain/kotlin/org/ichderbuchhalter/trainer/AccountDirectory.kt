package org.ichderbuchhalter.trainer

internal class AccountDirectory(
    private val model: EditorModel,
    private val select: (String) -> Unit,
    private val returnFocus: () -> Unit,
) {
    private val copy = trainerText(model.language)
    private val dialog = element("dialog", css = "account-directory")
    private val list = element("div", css = "account-directory-list")
    private var closed = false

    init {
        dialog.setAttribute("aria-label", copy.directory)
        val heading = element("div", css = "account-directory-heading")
        heading.appendChild(element("h2", copy.directory))
        heading.appendChild(button(copy.close) { close() })
        dialog.appendChild(heading)
        val search = textInput("search", copy.search, "") { render(it) }
        search.type = "search"
        search.placeholder = copy.search
        dialog.appendChild(search)
        dialog.appendChild(list)
        dialog.addEventListener("close", { _: dynamic -> finish() })
        document.body.appendChild(dialog)
        render("")
        dialog.showModal()
        search.focus()
    }

    private fun render(query: String) {
        list.replaceChildren()
        val matching = model.accounts.filter {
            "${it.code.orEmpty()} ${it.name}".lowercase().contains(query.trim().lowercase())
        }
        matching.forEach { account ->
            val label = listOfNotNull(account.code, account.name).joinToString(" ")
            val choice = button(label) {
                select(checkNotNull(account.code))
                close()
            }
            if (account.code == null) {
                choice.disabled = true
                choice.title = copy.missingCode
            }
            list.appendChild(choice)
        }
        if (matching.isEmpty()) list.appendChild(element("p", copy.empty))
        if (model.accounts.any { it.code == null }) list.appendChild(element("p", copy.missingCode))
    }

    fun close() {
        dialog.close()
        finish()
    }

    private fun finish() {
        if (closed) return
        closed = true
        dialog.remove()
        returnFocus()
    }
}
