package org.ichderbuchhalter.trainer

internal data class CalculationText(
    val correct: String, val source: String, val posting: String, val decimalHint: (Int) -> String,
    val feedback: Map<String, String>,
)

internal fun calculationText(language: String): CalculationText = when (language) {
    "de" -> CalculationText("Die Berechnung ist richtig.", "Ursprung", "Buchungssatz",
        { "Normale Zahl mit bis zu $it Nachkommastellen; ohne Währungszeichen." }, mapOf(
            "follow_through" to "Die Fortsetzung stimmt mit Ihren vorherigen Angaben überein; der frühere Fehler bleibt bestehen.",
            "dependency_unavailable" to "Eine vorherige Zahl fehlt. Die Musterlösung bleibt prüfbar.",
            "dependency_division_by_zero" to "Ihre vorherige Antwort führt zu einer Division durch null. Die Musterlösung bleibt prüfbar.",
            "incomplete" to "Vervollständigen Sie die Zahl.", "invalid_amount" to "Ungültiges Zahlenformat.",
            "missing_field" to "Eine erforderliche Antwort fehlt.", "extra_field" to "Eine zusätzliche Antwort wurde eingegeben.",
            "duplicate_field" to "Ein Feld wurde mehrfach beantwortet.", "unexpected_posting" to "Diese Aufgabe enthält keinen Buchungssatz.",
        ))
    "en" -> CalculationText("The calculation is correct.", "Source", "Journal entry",
        { "Ordinary number with up to $it decimal places; without currency symbols." }, mapOf(
            "follow_through" to "The continuation matches your earlier entries; the earlier error remains.",
            "dependency_unavailable" to "An earlier number is missing. The reference answer can still earn points.",
            "dependency_division_by_zero" to "Your earlier answer causes division by zero. The reference answer can still earn points.",
            "incomplete" to "Complete the number.", "invalid_amount" to "Invalid number format.",
            "missing_field" to "A required answer is missing.", "extra_field" to "An extra answer was entered.",
            "duplicate_field" to "A field was answered more than once.", "unexpected_posting" to "This exercise has no journal entry.",
        ))
    else -> CalculationText("Розрахунок правильний.", "Джерело", "Проведення",
        { "Звичайне число, до $it знаків після коми; без позначення валюти." }, mapOf(
            "follow_through" to "Продовження узгоджене з вашими попередніми даними; попередня помилка залишається.",
            "dependency_unavailable" to "Попереднього числа немає. Перевірка за еталоном залишається доступною.",
            "dependency_division_by_zero" to "Попередня відповідь спричинила ділення на нуль. Перевірка за еталоном залишається доступною.",
            "incomplete" to "Завершіть введення числа.", "invalid_amount" to "Неправильний формат числа.",
            "missing_field" to "Пропущена обов’язкова відповідь.", "extra_field" to "Введено зайву відповідь.",
            "duplicate_field" to "На поле надано повторну відповідь.", "unexpected_posting" to "У цій вправі немає проведення.",
        ))
}
