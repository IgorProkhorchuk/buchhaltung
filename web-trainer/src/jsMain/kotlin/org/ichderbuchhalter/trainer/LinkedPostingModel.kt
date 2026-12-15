package org.ichderbuchhalter.trainer

import org.ichderbuchhalter.core.linkedposting.LinkedPostingSpecification

internal class LinkedPostingDraft {
    val steps = mutableMapOf<String, PostingDraft>()
}

internal data class LinkedPostingEditorStep(val id: String, val model: EditorModel)

internal data class LinkedPostingModel(
    val key: DraftKey,
    val language: String,
    val specification: LinkedPostingSpecification,
    val steps: List<LinkedPostingEditorStep>,
) {
    companion object {
        fun from(data: dynamic): LinkedPostingModel {
            val specification = LinkedPostingDefinition.from(data.exercise.specification)
            return LinkedPostingModel(DraftKey.from(data), data.language as String, specification,
                specification.steps.map { LinkedPostingEditorStep(it.id, EditorModel.from(data, it.posting)) })
        }
    }
}
