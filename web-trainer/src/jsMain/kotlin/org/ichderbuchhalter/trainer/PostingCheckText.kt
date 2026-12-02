package org.ichderbuchhalter.trainer

internal data class PostingCheckText(
    val check: String, val points: String, val correct: String, val moneyHint: String,
    val feedback: Map<String, String>,
)

internal fun postingCheckText(language: String): PostingCheckText = when (language) {
    "de" -> PostingCheckText(
        "Prüfen", "Punkte", "Der Buchungssatz ist richtig.", "Mit Cent eingeben: 1000 → 10,00 oder direkt 10,00.",
        mapOf(
            "wrong_account" to "Falsches Konto.", "wrong_amount" to "Falscher Betrag.",
            "mirrored_sides" to "Soll und Haben wurden vertauscht.",
            "unbalanced" to "Die Summen von Soll und Haben stimmen nicht überein.",
            "duplicate_row" to "Ein Konto wurde auf derselben Seite mehrfach eingetragen.",
            "extra_row" to "Zusätzliche Zeile.", "incomplete" to "Vervollständigen Sie Konto und Betrag.",
            "invalid_amount" to "Ungültiges Betragsformat.",
        ),
    )
    "en" -> PostingCheckText(
        "Check", "Points", "The journal entry is correct.", "Include cents: 1000 → 10.00, or enter 10.00 directly.",
        mapOf(
            "wrong_account" to "Incorrect account.", "wrong_amount" to "Incorrect amount.",
            "mirrored_sides" to "Debit and credit have been reversed.",
            "unbalanced" to "Debit and credit totals do not match.",
            "duplicate_row" to "An account appears more than once on the same side.",
            "extra_row" to "Extra row.", "incomplete" to "Complete the account and amount.",
            "invalid_amount" to "Invalid amount format.",
        ),
    )
    else -> PostingCheckText(
        "Перевірити", "Бали", "Проведення правильне.", "Разом із центами: 1000 → 10,00 або відразу 10,00.",
        mapOf(
            "wrong_account" to "Неправильний рахунок.", "wrong_amount" to "Неправильна сума.",
            "mirrored_sides" to "Переплутано дебет і кредит.",
            "unbalanced" to "Суми дебету й кредиту не збігаються.",
            "duplicate_row" to "Рахунок повторюється на тій самій стороні.",
            "extra_row" to "Зайвий рядок.", "incomplete" to "Завершіть введення рахунку та суми.",
            "invalid_amount" to "Неправильний формат суми.",
        ),
    )
}
