package org.ichderbuchhalter.generation

import java.nio.file.Path

/** Supplies explicit contract metadata for the lesson and its exercise in both translations. */
internal class MetadataLessonFixture(directory: Path) {
    val lesson = SplitLessonFixture(directory)

    fun change(target: String, language: String = "uk", transform: (String) -> String) {
        lesson.change(kind(target), language) { it.replace(block, transform(block)) }
    }

    fun path(target: String, language: String = "uk"): Path = lesson.file(kind(target), language)

    private fun kind(target: String) = if (target == "lesson") "theory" else "practice"

    private val block: String get() = verifiedContentMetadata
}

internal val verifiedContentMetadata: String = """
    метадані:
      tax_year: 2026
      effective_date: 2026-01-01
      sources:
        - id: hgb-238
          url: https://www.gesetze-im-internet.de/hgb/__238.html
      review_status: verified
      last_verified_date: 2026-12-01
      translation_review_status:
        de: verified
        uk: verified
""".trimIndent()

internal fun withVerifiedLessonMetadata(source: String): String =
    source.replaceFirst("\n---", "\n$verifiedContentMetadata\n---")

internal fun withVerifiedExerciseMetadata(source: String): String =
    source.replace(Regex("(?m)^тип: .+$")) { "${it.value}\n$verifiedContentMetadata" }
