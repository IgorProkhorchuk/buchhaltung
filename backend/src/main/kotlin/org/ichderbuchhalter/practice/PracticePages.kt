package org.ichderbuchhalter.practice

import io.quarkus.qute.RawString
import jakarta.enterprise.context.ApplicationScoped
import kotlinx.serialization.json.*
import org.ichderbuchhalter.course.CourseCatalog
import org.ichderbuchhalter.course.LanguageLink
import org.ichderbuchhalter.theory.TheoryCatalog
import org.ichderbuchhalter.theory.TheoryMarkdown

@ApplicationScoped
class PracticePages(
    private val catalog: TheoryCatalog,
    private val courses: CourseCatalog,
    private val content: PracticeContent,
    private val markdown: TheoryMarkdown,
) {
    private val languages = mapOf("uk" to "Українська", "de" to "Deutsch", "en" to "English")

    fun find(
        track: String, id: String, requestedLanguage: String?, browserLanguages: List<String>, preview: Boolean = false,
    ): PracticeView? {
        val course = courses.find(track) ?: return null
        val entry = catalog.lessons(track, preview).firstOrNull { it.lesson.id == id } ?: return null
        val language = requestedLanguage?.takeIf { it in languages }
            ?: browserLanguages.firstOrNull { it in languages } ?: "uk"
        if (language !in entry.course.languages) return PracticeLanguageChoice("/courses/$track?lang=$language")
        val exercises = content.postings(entry, preview)
        if (exercises.isEmpty()) return null
        val accounts = content.accounts(entry, preview) ?: return null
        val prefix = if (preview) "/preview" else ""
        val base = "$prefix/courses/$track/lessons/$id"
        val models = exercises.map { exercise ->
            buildJsonObject {
                put("track_id", entry.course.trackId)
                put("lesson_id", id)
                put("language", language)
                put("plan_id", if (track == "de") "SKR03" else "UA291")
                put("exercise", exercise)
                put("accounts", accounts)
            }
        }
        return PracticePage(
            track, language, entry.lesson.title.getValue(language), course.title.getValue(language),
            entry.module.title.getValue(language), "/courses/$track?lang=$language#${entry.module.id}",
            "$base/theory?lang=$language", entry.course.languages.map {
                LanguageLink(it, languages.getValue(it), "$base/practice?lang=$it", it == language)
            }, preview, exercises.map {
                PracticeExercise(
                    it.getValue("title").jsonObject.getValue(language).jsonPrimitive.content,
                    RawString(markdown.render(it.getValue("prompt").jsonObject.getValue(language).jsonPrimitive.content)),
                )
            }, RawString(JsonArray(models).toString().replace("<", "\\u003c")),
        )
    }
}
