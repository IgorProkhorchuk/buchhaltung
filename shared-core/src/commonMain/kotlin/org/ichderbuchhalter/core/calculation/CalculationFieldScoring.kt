package org.ichderbuchhalter.core.calculation

import com.ionspin.kotlin.bignum.decimal.BigDecimal

/** Canonical scoring precedes derived scoring; each field contributes at most one point. */
internal class CalculationFieldScoring(private val specification: CalculationSpecification) {
    private val tolerance = BigDecimal.parseString(specification.tolerance)

    fun score(answers: Map<String, CalculationFieldAnswer>): List<CalculationFieldResult> {
        val previous = mutableMapOf<String, CalculationValue.Amount?>()
        val evaluator = CalculationExpressionEvaluator(specification.parameters, previous)
        return specification.fields.map { field ->
            val raw = answers[field.id]?.value
            val amount = read(raw, field)
            val derived = if (specification.followThrough == CalculationFollowThrough.SUBMITTED_DEPENDENCIES)
                evaluator.evaluate(field.formula) else null
            val result = score(field, raw, amount, derived)
            previous[field.id] = amount?.let {
                val sources = if (result.earnedPoints == 0) setOf(field.id) else result.followThroughSources
                CalculationValue.Amount(it, sources)
            }
            result
        }
    }

    private fun score(
        field: CalculationField,
        raw: String?,
        amount: BigDecimal?,
        derived: CalculationValue?,
    ): CalculationFieldResult {
        val diagnostic = if (derived is CalculationValue.Failure) setOf(derived.code) else emptySet()
        if (amount != null && matches(amount, BigDecimal.parseString(field.reference)))
            return CalculationFieldResult(field.id, 1, diagnostic)
        if (amount != null && derived is CalculationValue.Amount && matches(amount, derived.value)) {
            return CalculationFieldResult(field.id, 1,
                if (derived.sources.isEmpty()) emptySet() else setOf("follow_through"), derived.sources)
        }
        val error = when {
            raw == null -> "incomplete"
            amount == null -> "invalid_amount"
            else -> "wrong_amount"
        }
        return CalculationFieldResult(field.id, 0, setOf(error) + diagnostic)
    }

    private fun matches(actual: BigDecimal, expected: BigDecimal): Boolean = (actual - expected).abs() <= tolerance

    private fun read(raw: String?, field: CalculationField): BigDecimal? {
        if (raw == null) return null
        val valid = when (field.inputKind) {
            CalculationInputKind.MONEY -> Regex("-?[0-9]+\\.[0-9]{2}").matches(raw)
            CalculationInputKind.DECIMAL -> Regex("-?[0-9]+(?:\\.[0-9]+)?").matches(raw) &&
                raw.substringAfter('.', "").length <= field.scale
        }
        return raw.takeIf { valid }?.let(BigDecimal::parseString)
    }
}
