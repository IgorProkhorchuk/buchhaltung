package org.ichderbuchhalter.core.money

sealed interface MoneyInputResult {
    data class Complete(val canonical: String) : MoneyInputResult
    data object Incomplete : MoneyInputResult
    data object Invalid : MoneyInputResult
}
