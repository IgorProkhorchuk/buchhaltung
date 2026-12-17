package org.ichderbuchhalter.trainer

internal interface ExerciseEditor {
    fun unmount()
}

internal class LearningSession {
    private val drafts = mutableMapOf<DraftKey, PostingDraft>()
    private val linkedPostings = mutableMapOf<DraftKey, LinkedPostingDraft>()
    private val fullCycles = mutableMapOf<DraftKey, FullCycleDraft>()
    private val calculations = mutableMapOf<DraftKey, CalculationDraft>()
    private val documents = mutableMapOf<DraftKey, DocumentDraft>()
    private val choices = mutableMapOf<DraftKey, MutableSet<String>>()
    private val classifications = mutableMapOf<DraftKey, MutableMap<String, String>>()
    private val balanceChanges = mutableMapOf<DraftKey, BalanceChangeDraft>()
    private val matchings = mutableMapOf<DraftKey, MutableMap<String, String>>()
    private val assistance = mutableMapOf<DraftKey, ExerciseHelpState>()
    private val mounted = mutableListOf<Pair<dynamic, ExerciseEditor>>()

    fun mount(root: dynamic, data: dynamic) {
        val previous = mounted.firstOrNull { it.first === root }
        previous?.second?.unmount()
        mounted.remove(previous)
        val help = ExerciseHelpView(ExerciseHelpModel.from(data),
            assistance.getOrPut(DraftKey.from(data)) { ExerciseHelpState() })
        val editorRoot = element("div")
        root.replaceChildren(editorRoot, help.root)
        val editor = when (data.exercise.type as Int) {
            1 -> {
                when (data.exercise.specification.mode as String) {
                    "choice" -> {
                        val model = ChoiceModel.from(data)
                        ChoiceEditor(editorRoot, model, choices.getOrPut(model.key) { mutableSetOf() }, help)
                    }
                    "classification" -> {
                        val model = ClassificationModel.from(data)
                        ClassificationEditor(editorRoot, model, classifications.getOrPut(model.key) { mutableMapOf() }, help)
                    }
                    "matching" -> {
                        val model = MatchingModel.from(data)
                        MatchingEditor(editorRoot, model, matchings.getOrPut(model.key) { mutableMapOf() }, help)
                    }
                    else -> error("Unsupported Type 1 mode")
                }
            }
            2 -> {
                val model = BalanceChangeModel.from(data)
                BalanceChangeEditor(editorRoot, model, balanceChanges.getOrPut(model.key) { BalanceChangeDraft() }, help)
            }
            3 -> {
                val model = EditorModel.from(data)
                PostingEditor(editorRoot, model, drafts.getOrPut(model.key) { PostingDraft() }, help)
            }
            4 -> {
                val model = LinkedPostingModel.from(data)
                LinkedPostingEditor(editorRoot, model, linkedPostings.getOrPut(model.key) { LinkedPostingDraft() }, help)
            }
            5 -> {
                val model = FullCycleModel.from(data)
                FullCycleEditor(editorRoot, model, fullCycles.getOrPut(model.base.key) { FullCycleDraft() }, help)
            }
            6 -> {
                val model = CalculationModel.from(data)
                CalculationEditor(editorRoot, model, calculations.getOrPut(model.key) { CalculationDraft() }, help)
            }
            7 -> {
                val model = DocumentModel.from(data)
                DocumentEditor(editorRoot, model, documents.getOrPut(model.posting.key) { DocumentDraft() }, help)
            }
            else -> error("Unsupported exercise type")
        }
        mounted.add(Pair<dynamic, ExerciseEditor>(root, editor))
    }

    fun unmount() {
        mounted.forEach {
            it.second.unmount()
            it.first.replaceChildren()
        }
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
