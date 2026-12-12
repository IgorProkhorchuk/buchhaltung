package org.ichderbuchhalter.trainer

import kotlin.js.Promise
import kotlin.test.assertNotNull

/** Supplies the generated-page DOM contract and boots the existing application entry point. */
internal class GlossaryBrowser(val language: String = "uk", transform: (dynamic) -> Unit = {}) {
    private val document: dynamic = js("document")
    private val window: dynamic = js("window")
    val page = PostingBrowser()
    private val shell: dynamic = document.createElement("section")
    val link: dynamic = document.createElement("a")
    private val listeners = mutableListOf<() -> Unit>()
    private val oldLanguage: dynamic = document.documentElement.getAttribute("lang")
    private val oldTrack: dynamic = document.body.getAttribute("data-track")
    private val oldHistoryState: dynamic = window.history.state
    private val oldUrl = window.location.href as String
    private val oldScrollRestoration: dynamic = window.history.scrollRestoration
    private val storageKey = "ichderbuchhalter.course.de.language"
    private val oldStoredLanguage: dynamic = window.localStorage.getItem(storageKey)
    private val initialDialogs: List<dynamic> = dialogs()

    init {
        document.documentElement.lang = language
        document.body.dataset.track = "de"
        shell.setAttribute("data-learning-page", "")
        link.href = "#glossary-de-transit"
        link.setAttribute("data-glossary-term", "de-transit")
        link.textContent = if (language == "uk") "Кошти в дорозі" else "Geldtransit"
        val script = document.createElement("script")
        script.type = "application/json"
        script.id = "glossary-model"
        val model = glossaryBrowserModel()
        transform(model)
        script.textContent = JSON.stringify(model)
        shell.appendChild(link)
        shell.appendChild(script)
        shell.appendChild(page.root)
        document.body.appendChild(shell)
        page.mount(exerciseWithHelp(postingFixture(language = language)))
        // Navigation currently has no stop API. Record only the listeners installed by this boot.
        recordListeners(document) { recordListeners(window) { main() } }
    }

    fun open(): dynamic {
        link.focus()
        link.click()
        return card()
    }

    fun card(): dynamic {
        val dialog = document.querySelector("dialog[open]")
        assertNotNull(dialog, "Activating a glossary term must open its card without leaving the lesson")
        return dialog
    }

    fun dismiss(action: (dynamic) -> Unit = { it.requestClose() }): Promise<Unit> = Promise { resolve, _ ->
        val dialog = card()
        dialog.addEventListener("close", { _: dynamic -> resolve(Unit) }, js("({once:true})"))
        action(dialog)
    }

    fun close() {
        listeners.asReversed().forEach { it() }
        dialogs().filter { candidate -> initialDialogs.none { it === candidate } }.forEach { it.remove() }
        page.close()
        shell.remove()
        restoreAttribute(document.documentElement, "lang", oldLanguage)
        restoreAttribute(document.body, "data-track", oldTrack)
        window.history.replaceState(oldHistoryState, "", oldUrl)
        window.history.scrollRestoration = oldScrollRestoration
        if (oldStoredLanguage == null) window.localStorage.removeItem(storageKey)
        else window.localStorage.setItem(storageKey, oldStoredLanguage)
    }

    private fun recordListeners(target: dynamic, action: () -> Unit) {
        val original = target.addEventListener
        target.addEventListener = { type: String, listener: dynamic, options: dynamic ->
            original.call(target, type, listener, options)
            listeners += { target.removeEventListener(type, listener, options) }
        }
        try { action() } finally { target.addEventListener = original }
    }

    private fun dialogs(): List<dynamic> {
        val nodes = document.querySelectorAll("dialog")
        return (0 until (nodes.length as Int)).map { nodes.item(it) }
    }

    private fun restoreAttribute(target: dynamic, name: String, value: dynamic) {
        if (value == null) target.removeAttribute(name) else target.setAttribute(name, value)
    }
}

internal fun glossaryBrowserModel(): dynamic = JSON.parse<dynamic>("""
    {
      "schema_version":1,"kind":"glossary","track_id":"DE","version":1,"review_status":"verified",
      "terms":[{
        "id":"de-transit","original_language":"de","original_term":"Geldtransit",
        "names":{"uk":"Кошти в дорозі","de":"Geldtransit"},
        "definitions":{"uk":"UK-DEFINITION","de":"DE-DEFINITION"},
        "examples":{"uk":"UK-EXAMPLE","de":"DE-EXAMPLE"},
        "no_exact_equivalent":true,
        "difference_explanation":{"uk":"UK-DIFFERENCE","de":"DE-DIFFERENCE"}
      }]
    }
""".trimIndent())
