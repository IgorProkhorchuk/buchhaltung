package org.ichderbuchhalter.course

import jakarta.enterprise.context.ApplicationScoped
import kotlinx.serialization.json.Json

@ApplicationScoped
class CourseCatalog {
    private val courses = listOf("de", "ua").associateWith(::load)

    fun find(track: String): CourseOutline? = courses[track]

    private fun load(track: String): CourseOutline {
        val resource = checkNotNull(javaClass.getResourceAsStream("/syllabuses/$track.json")) {
            "Missing course syllabus: $track"
        }
        return resource.bufferedReader(Charsets.UTF_8).use { Json.decodeFromString(it.readText()) }
    }
}
