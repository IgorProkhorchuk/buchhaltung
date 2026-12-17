package org.ichderbuchhalter.trainer

internal data class FullCycleText(
    val stages: List<String>, val side: String, val balance: String,
    val debitTurnover: String, val creditTurnover: String, val correct: String, val source: String,
    val feedback: Map<String, String>,
)

internal fun fullCycleText(language: String): FullCycleText {
    val stages = when (language) {
        "de" -> listOf("Eröffnungsbilanz", "Geschäftsvorfälle", "Kontenabschluss", "Schlussbilanz")
        "en" -> listOf("Opening balance", "Transactions", "Account closing", "Final balance")
        else -> listOf("Початковий баланс", "Господарські операції", "Закриття рахунків", "Заключний баланс")
    }
    return when (language) {
        "de" -> FullCycleText(stages, "Seite", "Saldo", "Sollumsatz", "Habenumsatz", "Der Schritt ist richtig.", "Ursprung",
            structuralFeedback(stages, "Eintrag fehlt", "Zusätzlicher Eintrag", "Doppelter Eintrag") + mapOf(
                "follow_through" to "Die Fortsetzung stimmt mit Ihren vorherigen Angaben überein; der frühere Fehler bleibt bestehen.",
                "dependency_unavailable" to "Für die Berechnung fehlen vorherige gültige Angaben.",
                "account_not_closed" to "Das erforderliche Konto ist noch nicht abgeschlossen.",
                "unbalanced_opening" to "Die Eröffnungsbilanz ist nicht ausgeglichen.",
                "unbalanced_balance" to "Die Schlussbilanz ist nicht ausgeglichen.",
                "wrong_side" to "Falsche Kontoseite.", "incomplete" to "Vervollständigen Sie die Felder.",
            ))
        "en" -> FullCycleText(stages, "Side", "Balance", "Debit turnover", "Credit turnover", "The stage is correct.", "Source",
            structuralFeedback(stages, "Missing entry", "Extra entry", "Duplicate entry") + mapOf(
                "follow_through" to "The continuation matches your earlier entries; the earlier error remains.",
                "dependency_unavailable" to "Valid earlier entries are missing for this calculation.",
                "account_not_closed" to "The required account has not been closed.",
                "unbalanced_opening" to "The opening balance does not balance.",
                "unbalanced_balance" to "The final balance does not balance.",
                "wrong_side" to "Incorrect account side.", "incomplete" to "Complete the fields.",
            ))
        else -> FullCycleText(stages, "Сторона", "Сальдо", "Оборот дебету", "Оборот кредиту", "Етап виконано правильно.", "Джерело",
            structuralFeedback(stages, "Пропущений запис", "Зайвий запис", "Повторний запис") + mapOf(
                "follow_through" to "Продовження узгоджене з вашими попередніми даними; попередня помилка залишається.",
                "dependency_unavailable" to "Для обчислення бракує коректних попередніх даних.",
                "account_not_closed" to "Рахунок, який потрібно закрити, має ненульовий залишок.",
                "unbalanced_opening" to "Початковий баланс не сходиться.",
                "unbalanced_balance" to "Заключний баланс не сходиться.",
                "wrong_side" to "Неправильна сторона рахунку.", "incomplete" to "Заповніть поля.",
            ))
    }
}

private fun structuralFeedback(stages: List<String>, missing: String, extra: String, duplicate: String): Map<String, String> =
    listOf("opening", "operation", "closing", "balance").flatMapIndexed { index, key ->
        listOf("missing_$key" to "${stages[index]}: $missing.", "extra_$key" to "${stages[index]}: $extra.",
            "duplicate_$key" to "${stages[index]}: $duplicate.")
    }.toMap()
