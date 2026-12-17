package org.ichderbuchhalter.core.document

/** A repeated question cannot offer another attempt or replace its first submitted selection. */
internal class DocumentInput(specification: DocumentSpecification, answer: DocumentAnswer) {
    private val unique = answer.questions.distinctBy { it.id }
    private val expected = specification.questions.map { it.id }.toSet()
    val questions: Map<String, DocumentQuestionAnswer> = unique.filter { it.id in expected }.associateBy { it.id }
    val feedbackCodes: Set<String> = buildSet {
        if (unique.size != answer.questions.size) add("duplicate_question")
        if (!questions.keys.containsAll(expected)) add("missing_question")
        if (unique.any { it.id !in expected }) add("extra_question")
    }
}
