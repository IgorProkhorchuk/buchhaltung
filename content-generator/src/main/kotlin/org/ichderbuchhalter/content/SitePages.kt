package org.ichderbuchhalter.content

import io.quarkus.qute.RawString
import kotlinx.serialization.json.JsonArray

internal class SitePages(private val reader: AuthoringReader, private val templates: PageTemplates) {
    fun contents(course: SiteCourse, visible: Set<String>, preview: Boolean): String {
        val links = links(course.track, course.language, preview)
        val modules = course.sections.mapIndexed { index, section ->
            mapOf("id" to section.id, "number" to (index + 1).toString().padStart(2, '0'),
                "title" to section.title, "bodyHtml" to RawString(reader.render(section.body)),
                "lessons" to section.lessons.filter { it.slug in visible }.map {
                    mapOf("title" to it.title, "url" to lessonUrl(course, it, "theory", preview))
                })
        }
        return templates.render("course", course.language, mapOf(
            "track" to course.track, "language" to course.language, "title" to course.title,
            "description" to course.description, "supported" to true, "siteLanguages" to links,
            "courseLanguages" to links.filter { it["code"] in courseLanguages.getValue(course.track) },
            "modules" to modules, "preview" to preview,
        ))
    }

    fun languageChoice(track: String, preview: Boolean): String = templates.render("course", "en", mapOf(
        "track" to track, "language" to "en", "title" to "German accounting", "description" to "",
        "supported" to false, "siteLanguages" to links(track, "en", preview),
        "courseLanguages" to links(track, "en", preview).filter { it["code"] != "en" },
        "modules" to emptyList<Any>(), "preview" to preview,
    ))

    fun lesson(
        course: SiteCourse, section: SiteSection, lesson: SiteLesson,
        definitions: PracticeDefinitions, glossary: GlossaryCatalogue, revision: String, preview: Boolean,
    ): Map<String, String> {
        val practice = definitions.exercises(lesson, revision)
        val base = mapOf<String, Any?>(
            "track" to course.track, "language" to course.language, "title" to lesson.title,
            "courseTitle" to course.title, "moduleTitle" to section.title, "preview" to preview,
            "contentsUrl" to contentsUrl(course.track, course.language, preview),
            "courseLanguages" to lessonLinks(course, lesson, "theory", preview),
            "glossary" to glossary.forLesson(lesson, preview)?.let { RawString(it.toString().replace("<", "\\u003c")) },
        )
        val pages = mutableMapOf<String, String>()
        pages[lessonUrl(course, lesson, "theory", preview)] = templates.render("theory", course.language, base + mapOf(
            "estimatedMinutes" to lesson.minutes, "theoryHtml" to RawString(reader.render(lesson.body)),
            "practiceUrl" to if (practice.isEmpty()) null else lessonUrl(course, lesson, "practice", preview),
        ))
        if (practice.isNotEmpty()) {
            if (!preview && lesson.exercises.any {
                it["тип"] in setOf("проведення", "пов’язані проведення", "повний цикл", "класифікація", "аналіз документа") ||
                    (it["тип"] == "розрахунок" && "posting" in it)
            }) {
                definitions.requirePublishedAccounts()
            }
            pages[lessonUrl(course, lesson, "practice", preview)] = templates.render("practice", course.language, base + mapOf(
                "theoryUrl" to lessonUrl(course, lesson, "theory", preview),
                "courseLanguages" to lessonLinks(course, lesson, "practice", preview),
                "exercises" to practice.map { it.first },
                "models" to RawString(JsonArray(practice.map { it.second }).toString().replace("<", "\\u003c")),
            ))
        }
        return pages
    }

    private fun lessonLinks(course: SiteCourse, lesson: SiteLesson, kind: String, preview: Boolean) =
        courseLanguages.getValue(course.track).map { language ->
            mapOf("code" to language, "name" to languageNames.getValue(language),
                "url" to lessonUrl(course.copy(language = language), lesson, kind, preview),
                "current" to (language == course.language))
        }

    private fun links(track: String, language: String, preview: Boolean) = languageNames.map { (code, name) ->
        mapOf("code" to code, "name" to name, "url" to contentsUrl(track, code, preview), "current" to (code == language))
    }
}
