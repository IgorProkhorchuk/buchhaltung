package org.ichderbuchhalter.trainer

internal data class ChoiceText(
    val check: String, val points: String, val correct: String,
    val single: String, val multiple: String, val incomplete: String, val incorrect: String,
)

internal fun choiceText(language: String): ChoiceText = when (language) {
    "de" -> ChoiceText("Prüfen", "Punkte", "Die Antwort ist richtig.",
        "Wählen Sie eine Antwort.", "Wählen Sie alle richtigen Antworten.",
        "Wählen Sie eine Antwort aus.", "Die Auswahl ist nicht richtig. Versuchen Sie es erneut.")
    "en" -> ChoiceText("Check", "Points", "The answer is correct.",
        "Select one answer.", "Select all correct answers.",
        "Select an answer.", "The selection is incorrect. Try again.")
    else -> ChoiceText("Перевірити", "Бали", "Відповідь правильна.",
        "Оберіть одну відповідь.", "Оберіть усі правильні відповіді.",
        "Оберіть відповідь.", "Набір відповідей неправильний. Спробуйте ще раз.")
}
