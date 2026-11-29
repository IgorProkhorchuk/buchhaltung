package org.ichderbuchhalter.trainer

internal class LearningSession {
    private val drafts = mutableMapOf<DraftKey, PostingDraft>()
    private val mounted = mutableListOf<Pair<dynamic, PostingEditor>>()

    fun mount(root: dynamic, data: dynamic) {
        val previous = mounted.firstOrNull { it.first === root }
        previous?.second?.unmount()
        mounted.remove(previous)
        val model = EditorModel.from(data)
        val draft = drafts.getOrPut(model.key) { PostingDraft() }
        mounted.add(Pair<dynamic, PostingEditor>(root, PostingEditor(root, model, draft)))
    }

    fun unmount() {
        mounted.forEach { it.second.unmount() }
        mounted.clear()
    }
}

fun installTrainer() {
    val api = js("({})")
    api.createSession = {
        val session = LearningSession()
        val facade = js("({})")
        facade.mount = { root: dynamic, data: dynamic -> session.mount(root, data) }
        facade.unmount = { session.unmount() }
        facade
    }
    js("globalThis").learningTrainer = api
}

fun main() {
    installTrainer()
    if (document.readyState == "loading") {
        document.addEventListener("DOMContentLoaded", { _: dynamic -> LearningNavigation().start() }, js("({once:true})"))
    } else LearningNavigation().start()
}
