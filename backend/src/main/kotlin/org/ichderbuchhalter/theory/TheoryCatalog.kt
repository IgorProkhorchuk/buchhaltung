package org.ichderbuchhalter.theory

import jakarta.enterprise.context.ApplicationScoped
import kotlinx.serialization.json.Json
import java.nio.file.Path

@ApplicationScoped
class TheoryCatalog(private val files: ContentFiles) {
    fun lessons(track: String, preview: Boolean = false): List<CatalogueLesson> {
        if (track !in setOf("de", "ua")) return emptyList()
        val path = files.courseFile(track) ?: return emptyList()
        val course = Json.decodeFromString<ContentCourse>(files.read(path))
        require(course.schemaVersion == 1 && course.kind == "course" && course.trackId == track.uppercase())
        if (!preview && course.reviewStatus != "verified") return emptyList()
        return course.modules.flatMap { module ->
            module.lessons.mapNotNull { reference -> load(course, module, reference, path, preview) }
        }
    }

    fun text(entry: CatalogueLesson, language: String): String =
        files.read(files.resolve(entry.path, entry.lesson.theory.getValue(language)))

    private fun load(
        course: ContentCourse,
        module: ContentModule,
        reference: LessonReference,
        coursePath: Path,
        preview: Boolean,
    ): CatalogueLesson? {
        val path = files.resolve(coursePath, reference.file)
        val lesson = Json.decodeFromString<ContentLesson>(files.read(path))
        require(lesson.schemaVersion == 1 && lesson.kind == "lesson")
        require(lesson.id == reference.id && lesson.version == reference.version)
        require(lesson.trackId == course.trackId && lesson.moduleId == module.id)
        return if (preview || lesson.isPublished(course.languages)) CatalogueLesson(course, module, lesson, path)
        else null
    }
}

data class CatalogueLesson(
    val course: ContentCourse,
    val module: ContentModule,
    val lesson: ContentLesson,
    val path: Path,
)
