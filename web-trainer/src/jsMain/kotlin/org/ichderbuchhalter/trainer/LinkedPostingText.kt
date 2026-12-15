package org.ichderbuchhalter.trainer

internal data class LinkedPostingText(val step: String, val correct: String, val feedback: Map<String, String>)

internal fun linkedPostingText(language: String): LinkedPostingText = when (language) {
    "de" -> LinkedPostingText("Schritt", "Die zusammenhängenden Buchungen sind richtig.", mapOf(
        "missing_step" to "Ein erforderlicher Belegschritt fehlt. Erfassen Sie für jeden Beleg eine eigene Buchung.",
        "extra_step" to "Ein zusätzlicher Buchungsschritt wurde eingegeben.",
        "duplicate_step" to "Ein Buchungsschritt wurde mehrfach eingegeben.",
        "follow_through" to "Der Betrag wurde anhand Ihrer vorherigen Antwort angerechnet. Der frühere Fehler bleibt bestehen.",
        "dependency_unavailable" to "Der vorherige Betrag fehlt. Dieser Schritt wird anhand der Musterlösung geprüft.",
        "dependency_division_by_zero" to "Ihre vorherige Antwort führt zu einer Division durch null. Die Musterlösung bleibt prüfbar.",
    ))
    "en" -> LinkedPostingText("Step", "The linked postings are correct.", mapOf(
        "missing_step" to "A required document step is missing. Enter a separate posting for each document.",
        "extra_step" to "An extra posting step was entered.",
        "duplicate_step" to "A posting step was entered more than once.",
        "follow_through" to "The amount was credited using your previous answer. The earlier error remains.",
        "dependency_unavailable" to "The previous amount is missing. This step is checked against the reference answer.",
        "dependency_division_by_zero" to "Your previous answer causes division by zero. The reference answer can still earn points.",
    ))
    else -> LinkedPostingText("Крок", "Пов’язані проведення правильні.", mapOf(
        "missing_step" to "Пропущено обов’язковий крок документа. Запишіть окреме проведення для кожного документа.",
        "extra_step" to "Введено зайвий крок проведення.",
        "duplicate_step" to "Крок проведення введено повторно.",
        "follow_through" to "Суму зараховано за вашою попередньою відповіддю. Попередня помилка залишається.",
        "dependency_unavailable" to "Попередньої суми немає. Цей крок перевіряється за еталонною відповіддю.",
        "dependency_division_by_zero" to "Попередня відповідь спричинила ділення на нуль. Перевірка за еталоном залишається доступною.",
    ))
}
