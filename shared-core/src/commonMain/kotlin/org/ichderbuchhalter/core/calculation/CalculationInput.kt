package org.ichderbuchhalter.core.calculation

/** Only the first answer per identity participates in scoring or downstream dependencies. */
internal class CalculationInput(specification: CalculationSpecification, answer: CalculationAnswer) {
    private val unique = answer.fields.distinctBy { it.id }
    private val expected = specification.fields.map { it.id }.toSet()
    val fields: Map<String, CalculationFieldAnswer> = unique.filter { it.id in expected }.associateBy { it.id }
    val feedbackCodes: Set<String> = buildSet {
        if (unique.size != answer.fields.size) add("duplicate_field")
        if (!fields.keys.containsAll(expected)) add("missing_field")
        if (unique.any { it.id !in expected }) add("extra_field")
        if (specification.posting == null && answer.posting != null) add("unexpected_posting")
    }
}
