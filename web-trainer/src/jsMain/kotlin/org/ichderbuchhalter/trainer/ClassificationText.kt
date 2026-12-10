package org.ichderbuchhalter.trainer

internal data class ClassificationText(val choose: String, val incorrect: String, val extra: String)

internal fun classificationText(language: String): ClassificationText = when (language) {
    "de" -> ClassificationText("Wählen Sie eine Kategorie.", "Die Kategorie ist nicht richtig.", "Zusätzliche Zuordnung.")
    "en" -> ClassificationText("Select a category.", "The category is incorrect.", "Extra assignment.")
    else -> ClassificationText("Оберіть категорію.", "Категорія неправильна.", "Зайве зіставлення.")
}
