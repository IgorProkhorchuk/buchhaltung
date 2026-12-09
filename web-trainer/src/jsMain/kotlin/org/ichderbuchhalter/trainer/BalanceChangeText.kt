package org.ichderbuchhalter.trainer

internal data class BalanceChangeText(
    val type: String, val amount: String, val choose: String,
    val types: Map<String, String>, val feedback: Map<String, String>,
)

internal fun balanceChangeText(language: String): BalanceChangeText = when (language) {
    "de" -> BalanceChangeText("Art der Bilanzveränderung", "Änderung der Bilanzsumme", "Wählen Sie eine Art.",
        mapOf("asset_exchange" to "Aktivtausch", "liability_exchange" to "Passivtausch",
            "increase_both" to "Aktiv-Passiv-Mehrung", "decrease_both" to "Aktiv-Passiv-Minderung"),
        mapOf("wrong_change_type" to "Die Art der Bilanzveränderung ist nicht richtig.",
            "wrong_delta" to "Die Änderung der Bilanzsumme ist nicht richtig.",
            "incomplete" to "Vervollständigen Sie die Antwort.", "invalid_amount" to "Ungültiges Betragsformat."))
    "en" -> BalanceChangeText("Balance change type", "Change in balance total", "Select a type.",
        mapOf("asset_exchange" to "Exchange within assets", "liability_exchange" to "Exchange within liabilities and equity",
            "increase_both" to "Increase in assets and liabilities", "decrease_both" to "Decrease in assets and liabilities"),
        mapOf("wrong_change_type" to "The balance change type is incorrect.",
            "wrong_delta" to "The change in balance total is incorrect.",
            "incomplete" to "Complete the answer.", "invalid_amount" to "Invalid amount format."))
    else -> BalanceChangeText("Тип зміни балансу", "Зміна підсумку балансу", "Оберіть тип зміни.",
        mapOf("asset_exchange" to "Обмін в активі", "liability_exchange" to "Обмін у пасиві",
            "increase_both" to "Збільшення активу й пасиву", "decrease_both" to "Зменшення активу й пасиву"),
        mapOf("wrong_change_type" to "Неправильний тип зміни балансу.",
            "wrong_delta" to "Неправильна зміна підсумку балансу.",
            "incomplete" to "Завершіть відповідь.", "invalid_amount" to "Неправильний формат суми."))
}
