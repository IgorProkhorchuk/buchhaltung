package org.ichderbuchhalter.practice

import jakarta.enterprise.context.ApplicationScoped
import kotlinx.serialization.json.*
import org.ichderbuchhalter.theory.CatalogueLesson
import org.ichderbuchhalter.theory.ContentFiles
import org.ichderbuchhalter.theory.LessonMetadata

@ApplicationScoped
class PracticeContent(private val files: ContentFiles) {
    fun postings(entry: CatalogueLesson, preview: Boolean): List<JsonObject> = entry.lesson.exercises.mapNotNull { ref ->
        val path = files.resolve(entry.path, ref.file)
        val source = Json.parseToJsonElement(files.read(path)).jsonObject
        require(source.getValue("kind").jsonPrimitive.content == "exercise")
        require(source.getValue("schema_version").jsonPrimitive.int == 1)
        require(source.getValue("id").jsonPrimitive.content == ref.id)
        require(source.getValue("version").jsonPrimitive.int == ref.version)
        require(source.getValue("lesson_id").jsonPrimitive.content == entry.lesson.id)
        require(source.getValue("track_id").jsonPrimitive.content == entry.course.trackId)
        val metadata = Json.decodeFromJsonElement<LessonMetadata>(source.getValue("metadata"))
        val verified = metadata.reviewStatus == "verified" && metadata.lastVerifiedDate != null &&
            entry.course.languages.all { metadata.translationReviewStatus[it] == "verified" }
        if (source.getValue("type").jsonPrimitive.int != 3 || (!preview && !verified)) null
        else JsonObject(source.filterKeys { it in setOf("id", "version", "type", "title", "prompt") })
    }

    fun accounts(entry: CatalogueLesson, preview: Boolean): JsonObject? {
        val coursePath = checkNotNull(files.courseFile(entry.course.trackId.lowercase()))
        val path = files.resolve(coursePath, entry.course.accounts.file)
        val data = Json.parseToJsonElement(files.read(path)).jsonObject
        require(data.getValue("kind").jsonPrimitive.content == "accounts")
        require(data.getValue("track_id").jsonPrimitive.content == entry.course.trackId)
        require(data.getValue("version").jsonPrimitive.int == entry.course.accounts.version)
        return if (preview || data.getValue("review_status").jsonPrimitive.content == "verified") data else null
    }
}
