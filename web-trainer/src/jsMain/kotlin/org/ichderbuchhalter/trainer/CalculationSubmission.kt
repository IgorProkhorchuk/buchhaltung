package org.ichderbuchhalter.trainer

import org.ichderbuchhalter.core.calculation.*
import org.ichderbuchhalter.core.money.MoneyInput
import org.ichderbuchhalter.core.money.MoneyInputResult

internal data class CheckedCalculation(
    val result: CalculationResult,
    val invalidFields: Set<String>,
    val postingInput: PostingInput?,
)

/** Normalizes copies for checking while preserving every editable character in the session draft. */
internal class CalculationSubmission(private val model: CalculationModel) {
    fun check(draft: CalculationDraft): CheckedCalculation {
        val invalid = mutableSetOf<String>()
        val fields = model.specification.fields.map { field ->
            val raw = draft.values[field.id].orEmpty()
            val parsed = if (field.inputKind == CalculationInputKind.MONEY)
                MoneyInput.parse(raw, model.currency, allowSign = true) else decimal(raw, field.scale)
            if (parsed == MoneyInputResult.Invalid) invalid += field.id
            CalculationFieldAnswer(field.id, (parsed as? MoneyInputResult.Complete)?.canonical)
        }
        val posting = model.posting?.let { PostingSubmission(it).prepare(draft.posting) }
        val checked = CalculationChecker.check(model.specification, CalculationAnswer(fields, posting?.rows))
        val results = checked.fieldResults.map { field ->
            if (field.id in invalid) field.copy(feedbackCodes = field.feedbackCodes - "incomplete" + "invalid_amount") else field
        }
        val result = checked.copy(fieldResults = results,
            posting = checked.posting?.let { it.copy(feedbackCodes = it.feedbackCodes + checkNotNull(posting).feedbackCodes) },
            isCorrect = checked.isCorrect && invalid.isEmpty() && posting?.feedbackCodes.orEmpty().isEmpty())
        return CheckedCalculation(result, invalid, posting)
    }

    private fun decimal(raw: String, scale: Int): MoneyInputResult {
        val value = raw.trim()
        if (value.isEmpty() || value in setOf("-", "+")) return MoneyInputResult.Incomplete
        if (!Regex("[+-]?[0-9]+(?:[.,][0-9]*)?").matches(value)) return MoneyInputResult.Invalid
        if (value.endsWith('.') || value.endsWith(',')) return MoneyInputResult.Incomplete
        val canonical = value.replace(',', '.').removePrefix("+")
        if (canonical.substringAfter('.', "").length > scale) return MoneyInputResult.Invalid
        return MoneyInputResult.Complete(canonical)
    }
}
