package org.ichderbuchhalter.trainer

internal interface ExerciseEditor {
    fun unmount()
}

internal class LearningSession {
    private val drafts = mutableMapOf<DraftKey, PostingDraft>()
    private val choices = mutableMapOf<DraftKey, MutableSet<String>>()
    private val mounted = mutableListOf<Pair<dynamic, ExerciseEditor>>()

    fun mount(root: dynamic, data: dynamic) {
        val previous = mounted.firstOrNull { it.first === root }
        previous?.second?.unmount()
        mounted.remove(previous)
        val editor = when (data.exercise.type as Int) {
            1 -> {
                val model = ChoiceModel.from(data)
                ChoiceEditor(root, model, choices.getOrPut(model.key) { mutableSetOf() })
            }
            3 -> {
                val model = EditorModel.from(data)
                PostingEditor(root, model, drafts.getOrPut(model.key) { PostingDraft() })
            }
            else -> error("Unsupported exercise type")
        }
        mounted.add(Pair<dynamic, ExerciseEditor>(root, editor))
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
