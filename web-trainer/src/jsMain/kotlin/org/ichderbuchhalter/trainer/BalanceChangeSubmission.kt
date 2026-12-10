package org.ichderbuchhalter.trainer

import org.ichderbuchhalter.core.balancechange.BalanceChangeChecker
import org.ichderbuchhalter.core.balancechange.BalanceChangeResult
import org.ichderbuchhalter.core.money.MoneyInput
import org.ichderbuchhalter.core.money.MoneyInputResult

internal data class CheckedBalanceChange(val result: BalanceChangeResult, val amountInput: MoneyInputResult?)

/** Preserves raw input while adapting complete signed amounts to the core contract. */
internal class BalanceChangeSubmission(private val model: BalanceChangeModel) {
    private val checker = BalanceChangeChecker(model.referenceType, model.referenceDelta)

    fun check(draft: BalanceChangeDraft): CheckedBalanceChange {
        val parsed = if (model.referenceDelta == null) null else
            MoneyInput.parse(draft.amount, model.currency, allowSign = true)
        val result = checker.check(draft.changeType, (parsed as? MoneyInputResult.Complete)?.canonical)
        val codes = result.feedbackCodes.toMutableSet()
        if (parsed == MoneyInputResult.Invalid) {
            if (draft.changeType != null) codes.remove("incomplete")
            codes.add("invalid_amount")
        }
        return CheckedBalanceChange(result.copy(feedbackCodes = codes), parsed)
    }
}
