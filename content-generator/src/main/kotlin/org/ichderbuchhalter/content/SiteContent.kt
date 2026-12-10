package org.ichderbuchhalter.content

import org.commonmark.node.Node
import java.nio.file.Path

internal data class SiteCourse(
    val track: String, val language: String, val title: String, val description: String,
    val plan: String, val path: Path, val sections: List<SiteSection>,
)

internal data class SiteSection(val id: String, val title: String, val body: Node, val lessons: List<SiteLesson>)

internal data class SiteLesson(
    val slug: String, val language: String, val title: String, val published: Boolean,
    val minutes: Int?, val theoryPath: Path, val practicePath: Path,
    val body: Node, val exercises: List<Map<String, Any?>>,
)

internal val courseLanguages = mapOf("de" to listOf("de", "uk"), "ua" to listOf("uk", "de", "en"))
internal val languageNames = mapOf("uk" to "Українська", "de" to "Deutsch", "en" to "English")
internal fun contentsUrl(track: String, language: String, preview: Boolean = false) =
    "${if (preview) "/preview" else ""}/courses/$track/$language/contents/"
internal fun lessonUrl(course: SiteCourse, lesson: SiteLesson, kind: String, preview: Boolean) =
    "${if (preview) "/preview" else ""}/courses/${course.track}/${course.language}/${lesson.slug}/$kind/"
