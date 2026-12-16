package org.ichderbuchhalter.trainer

internal class LearningNavigation {
    private val session = LearningSession()
    private val glossary = GlossaryCards()
    private val window: dynamic = js("window")
    private var currentUrl = window.location.href as String
    private var pending: dynamic = null

    fun start() {
        if (document.querySelector("[data-learning-page]") == null) return
        mount()
        window.history.replaceState(js("({scroll:0})"), "", currentUrl)
        window.history.scrollRestoration = "manual"
        document.addEventListener("click", { event: dynamic -> click(event) })
        window.addEventListener("popstate", { event: dynamic ->
            navigate(window.location.href as String, false, (event.state?.scroll as Int?) ?: 0)
        })
    }

    private fun mount() {
        glossary.mount()
        val data = document.getElementById("practice-models")
        if (data != null) {
            val models = JSON.parse<dynamic>(data.textContent as String)
            val roots = document.querySelectorAll("[data-exercise-editor]")
            for (index in 0 until (roots.length as Int)) session.mount(roots.item(index), models[index])
        }
        val language = document.documentElement.lang as String
        val track = document.body.dataset.track as String
        window.localStorage.setItem("ichderbuchhalter.course.$track.language", language)
    }

    private fun click(event: dynamic) {
        if (event.defaultPrevented == true || event.button != 0 || event.ctrlKey == true ||
            event.metaKey == true || event.shiftKey == true || event.altKey == true) return
        val term = event.target.closest("a[data-glossary-term]")
        if (term != null) {
            event.preventDefault()
            glossary.open(term.dataset.glossaryTerm as String, term)
            return
        }
        val link = event.target.closest("a[data-learning-link]") ?: return
        if (link.origin != window.location.origin || link.target == "_blank") return
        event.preventDefault()
        val state = js("({})")
        state.scroll = window.scrollY
        window.history.replaceState(state, "", currentUrl)
        navigate(link.href as String, true)
    }

    private fun navigate(url: String, push: Boolean, scroll: Int = 0) {
        pending?.abort()
        val controller = js("new AbortController()")
        pending = controller
        val options = js("({})")
        options.signal = controller.signal
        window.fetch(url, options).then({ response: dynamic ->
            if (response.ok != true) error("Learning page unavailable")
            response.text()
        }).then({ source: dynamic ->
            if (controller.signal.aborted != true) replace(source as String, url, push, scroll)
        }).`catch`({ error: dynamic ->
            if (error.name != "AbortError") {
                if (!push) window.history.replaceState(null, "", currentUrl)
                showError()
            }
        })
    }

    private fun replace(source: String, url: String, push: Boolean, scroll: Int) {
        val parser = js("new DOMParser()")
        val next = parser.parseFromString(source, "text/html")
        check(next.querySelector("[data-learning-page]") != null) { "Expected a learning page" }
        session.unmount()
        val nodes = next.body.childNodes
        val fragment = document.createDocumentFragment()
        while ((nodes.length as Int) > 0) fragment.appendChild(nodes.item(0))
        document.body.replaceChildren(fragment)
        document.body.className = next.body.className
        document.body.dataset.track = next.body.dataset.track
        document.body.dataset.language = next.body.dataset.language
        document.body.dataset.supported = next.body.dataset.supported
        document.documentElement.lang = next.documentElement.lang
        document.title = next.title
        currentUrl = url
        if (push) window.history.pushState(js("({scroll:0})"), "", url)
        mount()
        window.scrollTo(0, scroll)
        document.getElementById("main").setAttribute("tabindex", "-1")
        document.getElementById("main").focus(js("({preventScroll:true})"))
    }

    private fun showError() {
        var feedback = document.getElementById("learning-navigation-error")
        if (feedback == null) {
            feedback = element("p", css = "learning-error")
            feedback.id = "learning-navigation-error"
            feedback.setAttribute("role", "alert")
            document.getElementById("main").prepend(feedback)
        }
        feedback.textContent = trainerText(document.documentElement.lang as String).networkError
    }
}
