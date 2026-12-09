package org.ichderbuchhalter.trainer

internal fun exerciseIncorrectText(language: String): String = when (language) {
    "de" -> "Die Antwort enthält Fehler."
    "en" -> "The answer contains errors."
    else -> "Відповідь містить помилки."
}
