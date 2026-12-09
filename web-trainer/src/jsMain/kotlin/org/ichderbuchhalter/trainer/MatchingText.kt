package org.ichderbuchhalter.trainer

internal data class MatchingText(val choose: String, val incorrect: String, val extra: String, val reused: String)

internal fun matchingText(language: String): MatchingText = when (language) {
    "de" -> MatchingText("Wählen Sie eine Zuordnung.", "Die Zuordnung ist nicht richtig.",
        "Zusätzliche Zuordnung.", "Ein rechtes Element wurde mehrfach verwendet.")
    "en" -> MatchingText("Select a match.", "The match is incorrect.",
        "Extra assignment.", "A right-hand item was used more than once.")
    else -> MatchingText("Оберіть відповідність.", "Неправильна відповідність.",
        "Зайве зіставлення.", "Правий елемент використано кілька разів.")
}
