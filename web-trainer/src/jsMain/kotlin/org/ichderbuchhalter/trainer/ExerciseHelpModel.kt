package org.ichderbuchhalter.trainer

internal data class ExerciseHint(val id: String, val text: String)

internal data class ExerciseHelpModel(
    val language: String,
    val hints: List<ExerciseHint>,
    val solution: String?,
    val feedback: Map<String, String>,
) {
    companion object {
        fun from(data: dynamic): ExerciseHelpModel {
            val language = data.language as String
            val hints = data.exercise.hints
            val solution = data.exercise.solution_explanation
            val messages = data.exercise.feedback
            return ExerciseHelpModel(language,
                if (hints == null) emptyList() else (0 until (hints.length as Int)).map {
                    ExerciseHint(hints[it].id as String, hints[it].text[language] as String)
                },
                if (solution == null) null else solution[language] as String?,
                if (messages == null) emptyMap() else
                    (js("Object").keys(messages) as Array<String>).associateWith { messages[it][language] as String },
            )
        }
    }
}
