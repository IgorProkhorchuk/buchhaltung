package org.ichderbuchhalter.trainer

internal data class ExerciseHelpText(
    val hint: String, val solution: String, val hintsTitle: String, val solutionTitle: String,
    val assisted: String, val independent: String,
)

internal fun exerciseHelpText(language: String): ExerciseHelpText = when (language) {
    "de" -> ExerciseHelpText("Hinweis anzeigen", "Lösung anzeigen", "Hinweise", "Lösung",
        "Mit Hilfe gelöst", "Selbstständig gemeistert")
    "en" -> ExerciseHelpText("Show hint", "Show solution", "Hints", "Solution",
        "Completed with help", "Mastered independently")
    else -> ExerciseHelpText("Показати підказку", "Показати розв’язок", "Підказки", "Розв’язок",
        "Виконано з підказкою", "Засвоєно самостійно")
}
