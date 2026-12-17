package org.ichderbuchhalter.trainer

import kotlin.js.Promise
import kotlin.test.assertNotNull

/** Serves the generated-page DOM contract at the fetch boundary; navigation/session/history remain real. */
internal class ExerciseNavigationBrowser(private val model: (String) -> dynamic) {
    private val document: dynamic = js("document")
    private val window: dynamic = js("window")
    private val originalBody: dynamic = document.createDocumentFragment()
    private val bodyAttributes = attributes(document.body)
    private val oldLanguage: dynamic = document.documentElement.getAttribute("lang")
    private val oldTitle: String = document.title as String
    private val oldUrl: String = window.location.href as String
    private val oldState: dynamic = window.history.state
    private val oldRestoration: dynamic = window.history.scrollRestoration
    private val oldFetch: dynamic = window.fetch
    private val languageKey = "ichderbuchhalter.course.de.language"
    private val oldStoredLanguage: dynamic = window.localStorage.getItem(languageKey)
    private val listeners = mutableListOf<() -> Unit>()
    private val waiting = mutableListOf<() -> Unit>()
    val methods = mutableListOf<String>()

    fun start() {
        while (document.body.firstChild != null) originalBody.appendChild(document.body.firstChild)
        val parser = js("new DOMParser()")
        document.body.innerHTML = parser.parseFromString(html("practice-uk"), "text/html").body.innerHTML
        document.documentElement.lang = "uk"
        document.body.dataset.track = "de"
        window.history.replaceState(null, "", url("practice-uk"))
        window.fetch = { address: dynamic, options: dynamic ->
            val method: String = (options?.method as String?) ?: "GET"
            methods.add(method)
            val marker = (address as String).substringAfterLast('/')
            val response = js("({ok:true})")
            response.text = { Promise.resolve(html(marker)) }
            Promise.resolve<dynamic>(response)
        }
        recordListeners(document) { recordListeners(window) { main() } }
    }

    fun editorRoot(): dynamic {
        val root = document.getElementById("exercise-navigation-editor")
        assertNotNull(root, "The practice page must contain its exercise editor")
        return root
    }

    fun language(): String = document.documentElement.lang as String

    fun go(marker: String): Promise<Unit> = awaitPage(marker) {
        val link = document.querySelector("a[data-test-target='$marker']")
        assertNotNull(link, "The generated page must link to $marker")
        link.click()
    }

    fun back(marker: String): Promise<Unit> = awaitPage(marker) { window.history.back() }
    fun forward(marker: String): Promise<Unit> = awaitPage(marker) { window.history.forward() }

    fun close() {
        waiting.forEach { it() }
        listeners.asReversed().forEach { it() }
        listeners.clear()
        document.body.replaceChildren(originalBody)
        val current = attributes(document.body)
        current.keys.forEach { document.body.removeAttribute(it) }
        bodyAttributes.forEach { (key, value) -> document.body.setAttribute(key, value) }
        if (oldLanguage == null) document.documentElement.removeAttribute("lang") else document.documentElement.lang = oldLanguage
        document.title = oldTitle
        window.history.replaceState(oldState, "", oldUrl)
        window.history.scrollRestoration = oldRestoration
        window.fetch = oldFetch
        if (oldStoredLanguage == null) window.localStorage.removeItem(languageKey)
        else window.localStorage.setItem(languageKey, oldStoredLanguage)
    }

    private fun awaitPage(marker: String, action: () -> Unit): Promise<Unit> = Promise { resolve, reject ->
        var observer: dynamic = null
        var timeout: dynamic = null
        val stop: () -> Unit = {
            observer?.disconnect()
            window.clearTimeout(timeout)
        }
        val callback: dynamic = { _: dynamic, _: dynamic ->
            if (document.querySelector("[data-test-page='$marker']") != null) {
                stop()
                resolve(Unit)
            }
        }
        observer = js("new MutationObserver(callback)")
        observer.observe(document.body, js("({childList:true,subtree:true})"))
        timeout = window.setTimeout({
            stop()
            reject(IllegalStateException("Navigation did not display $marker"))
        }, 3000)
        waiting += stop
        action()
    }

    private fun recordListeners(target: dynamic, action: () -> Unit) {
        val original = target.addEventListener
        target.addEventListener = { type: String, listener: dynamic, options: dynamic ->
            original.call(target, type, listener, options)
            listeners += { target.removeEventListener(type, listener, options) }
        }
        try { action() } finally { target.addEventListener = original }
    }

    private fun attributes(node: dynamic): Map<String, String> = (0 until (node.attributes.length as Int)).associate {
        val attribute = node.attributes.item(it)
        (attribute.name as String) to (attribute.value as String)
    }

    private fun url(marker: String) = "/__exercise_navigation_tests__/$marker"

    private fun html(marker: String): String {
        require(marker in setOf("practice-uk", "practice-de", "theory")) { "Unexpected page request: $marker" }
        val language = if (marker == "practice-de") "de" else "uk"
        val content = if (marker == "theory") "<p>THEORY</p>" else
            "<div id='exercise-navigation-editor' data-exercise-editor></div>" +
                "<script type='application/json' id='practice-models'>[${JSON.stringify(model(language))}]</script>"
        val links = listOf("practice-uk", "practice-de", "theory").joinToString("") {
            "<a href='${url(it)}' data-learning-link data-test-target='$it'>$it</a>"
        }
        val body = "<main id='main' data-learning-page data-test-page='$marker'>$links$content</main>"
        return "<html lang='$language'><head><title>$marker</title></head><body data-track='de'>$body</body></html>"
    }
}
