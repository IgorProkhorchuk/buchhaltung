package org.ichderbuchhalter.generation

import java.nio.file.Path
import java.nio.file.Files
import kotlin.io.path.writeText

/** Matching has its own localized labels and needs no account catalogue. */
internal class MatchingContentFixture(directory: Path) {
    val lesson = SplitLessonFixture(directory)

    init { Files.delete(lesson.source.resolve("de/accounts.json")) }

    fun author(reuseRight: Boolean = false) {
        listOf("uk", "de").forEach { language ->
            val term = if (language == "uk") "Термін" else "Begriff"
            val definition = if (language == "uk") "Визначення" else "Definition"
            lesson.file("practice", language).writeText("""
                ---
                мова: $language
                статус: перевірено
                ---
                ```practice
                тип: зіставлення
                умова: Match each term with its definition.
                повторювати_праві: ${if (reuseRight) "так" else "ні"}
                ліві:
                  a: $term A
                  b: $term B
                праві:
                  x: $definition X
                  y: $definition Y
                еталон:
                  a: x
                  b: ${if (reuseRight) "x" else "y"}
                ```
            """.trimIndent().let(::withVerifiedExerciseMetadata))
        }
    }

    fun change(transform: (String) -> String) {
        listOf("uk", "de").forEach { language -> lesson.change("practice", language, transform) }
    }
}
