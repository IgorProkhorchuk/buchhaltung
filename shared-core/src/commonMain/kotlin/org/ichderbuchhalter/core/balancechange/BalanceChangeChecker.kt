package org.ichderbuchhalter.core.balancechange

import com.ionspin.kotlin.bignum.decimal.BigDecimal

/** Receives canonical amounts; a null reference delta means only the change type is assessed. */
class BalanceChangeChecker(private val referenceChangeType: String, referenceDelta: String?) {
    private val referenceDelta = referenceDelta?.let(BigDecimal::parseString)

    fun check(changeType: String?, delta: String?): BalanceChangeResult {
        val codes = mutableSetOf<String>()
        val typePoints = when (changeType) {
            null -> {
                codes += "incomplete"
                0
            }
            referenceChangeType -> 1
            else -> {
                codes += "wrong_change_type"
                0
            }
        }
        val deltaPoints = if (referenceDelta == null) 0 else when {
            delta == null -> {
                codes += "incomplete"
                0
            }
            BigDecimal.parseString(delta).compareTo(referenceDelta) == 0 -> 1
            else -> {
                codes += "wrong_delta"
                0
            }
        }
        return BalanceChangeResult(typePoints + deltaPoints, if (referenceDelta == null) 1 else 2, codes)
    }
}

data class BalanceChangeResult(val earnedPoints: Int, val maxPoints: Int, val feedbackCodes: Set<String>) {
    val isCorrect: Boolean get() = earnedPoints == maxPoints && feedbackCodes.isEmpty()
}
