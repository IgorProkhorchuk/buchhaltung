package org.ichderbuchhalter.trainer

internal class FullCycleEditor(
    private val root: dynamic,
    private val model: FullCycleModel,
    private val draft: FullCycleDraft,
    help: ExerciseHelpView,
) : ExerciseEditor {
    private val copy = fullCycleText(model.base.language)
    private val posting = postingCheckText(model.base.language)
    private val fields = FullCycleAccountFields(model) { clear() }
    private val operations = mutableMapOf<String, PostingFields>()
    private val stages = copy.stages.map { title -> stage(title) }
    private val feedback = FullCycleFeedback(model, help)
    private val summary = ExerciseFeedbackView(posting.points, copy.correct, help, model.base.language)

    init {
        root.className = "full-cycle-editor"
        root.replaceChildren()
        renderBalances()
        renderOperations()
        stages.forEach { root.appendChild(it.root) }
        root.appendChild(button(posting.check, "posting-check") { check() })
        root.appendChild(summary.root)
    }

    private fun renderBalances() {
        model.specification.opening.forEach { reference ->
            val id = checkNotNull(reference.accountId)
            fields.balance(stages[0].body, id, draft.opening.getOrPut(id) { balanceDraft(id) })
        }
        model.specification.closingReference.forEach { reference ->
            val id = reference.accountId
            fields.closing(stages[2].body, id, draft.closing.getOrPut(id) {
                CycleClosingDraft(model.specification.normalSides.getValue(id))
            })
        }
        model.specification.balanceReference.forEach { reference ->
            val id = checkNotNull(reference.accountId)
            fields.balance(stages[3].body, id, draft.balance.getOrPut(id) { balanceDraft(id) })
        }
        listOf(0, 2, 3).forEach { index ->
            stages[index].body.className = "cycle-accounts"
            stages[index].root.appendChild(element("p", "${posting.moneyHint} (${model.base.currency})", "posting-money-hint"))
        }
    }

    private fun renderOperations() {
        model.operations.forEach { operation ->
            val group = element("fieldset", css = "cycle-operation")
            group.appendChild(element("legend", operation.prompt))
            val inputs = element("div")
            group.appendChild(inputs)
            stages[1].body.appendChild(group)
            operations[operation.id] = PostingFields(inputs, operation.model,
                draft.operations.getOrPut(operation.id) { PostingDraft() }) { clear() }
        }
    }

    private fun balanceDraft(id: String) = CycleBalanceDraft(model.specification.normalSides.getValue(id))

    private fun clear() {
        fields.markInvalid(emptySet())
        operations.values.forEach { it.clearInvalid() }
        stages.forEach { it.result.clear() }
        summary.clear()
    }

    private fun check() {
        clear()
        val checked = FullCycleSubmission(model).check(draft)
        fields.markInvalid(checked.invalidAmounts)
        operations.forEach { (id, fields) -> fields.markInvalid(checked.postingInputs.getValue(id).invalidRows) }
        stages.zip(feedback.stages(checked)).forEach { (stage, result) ->
            stage.result.show(result.earned, result.maximum, result.correct, result.messages)
        }
        val result = checked.result
        summary.show(result.earnedPoints, result.maxPoints, result.isCorrect, feedback.summary(checked))
    }

    private fun stage(title: String): Stage {
        val group = element("fieldset", css = "full-cycle-stage")
        group.appendChild(element("legend", title))
        val body = element("div")
        val result = ExerciseResultView(posting.points, copy.correct, model.base.language)
        group.appendChild(body)
        group.appendChild(result.root)
        return Stage(group, body, result)
    }

    override fun unmount() {
        operations.values.forEach { it.close() }
        root.replaceChildren()
    }

    private data class Stage(val root: dynamic, val body: dynamic, val result: ExerciseResultView)
}
