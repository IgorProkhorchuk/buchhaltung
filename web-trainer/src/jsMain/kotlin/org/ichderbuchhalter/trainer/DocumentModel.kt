package org.ichderbuchhalter.trainer

import org.ichderbuchhalter.core.document.DocumentQuestion
import org.ichderbuchhalter.core.document.DocumentSpecification

internal class DocumentDraft {
    val selected = mutableMapOf<String, MutableSet<String>>()
    val posting = PostingDraft()
}

internal data class DocumentField(val id: String, val label: String, val value: String)
internal data class DocumentQuestionModel(val id: String, val label: String, val options: List<ChoiceOption>)
internal data class DocumentModel(
    val posting: EditorModel,
    val template: String,
    val notice: String,
    val fields: List<DocumentField>,
    val questions: List<DocumentQuestionModel>,
    val specification: DocumentSpecification,
) {
    companion object {
        /** The generator validates content; this adapter selects translations and decodes the core contract. */
        fun from(data: dynamic): DocumentModel {
            val source = data.exercise.specification
            val language = data.language as String
            val posting = EditorModel.from(data, PostingDefinition.from(source.posting))
            val questions = (0 until (source.questions.length as Int)).map {
                val question = source.questions[it]
                DocumentQuestionModel(question.id as String, question.label[language] as String,
                    (0 until (question.options.length as Int)).map { index ->
                        val option = question.options[index]
                        ChoiceOption(option.id as String, option.label[language] as String)
                    })
            }
            val specification = DocumentSpecification(
                (0 until (source.questions.length as Int)).map {
                    val question = source.questions[it]
                    DocumentQuestion(question.id as String, strings(question.reference).toSet(), strings(question.document_field_ids))
                }, posting.specification,
            )
            return DocumentModel(posting, source.document.template as String, source.document.notice[language] as String,
                (0 until (source.document.fields.length as Int)).map {
                    val field = source.document.fields[it]
                    DocumentField(field.id as String, field.label[language] as String, field.value[language] as String)
                }, questions, specification)
        }

        private fun strings(data: dynamic): List<String> = (0 until (data.length as Int)).map { data[it] as String }
    }
}
