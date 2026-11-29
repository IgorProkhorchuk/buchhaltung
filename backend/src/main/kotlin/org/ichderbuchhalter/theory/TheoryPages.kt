package org.ichderbuchhalter.theory

import io.quarkus.qute.RawString
import jakarta.enterprise.context.ApplicationScoped
import org.ichderbuchhalter.course.CourseCatalog
import org.ichderbuchhalter.course.LanguageLink
import org.ichderbuchhalter.practice.PracticeContent

@ApplicationScoped
class TheoryPages(
    private val catalog: TheoryCatalog,
    private val courses: CourseCatalog,
    private val markdown: TheoryMarkdown,
    private val practice: PracticeContent,
) {
    private val languages = mapOf("uk" to "Українська", "de" to "Deutsch", "en" to "English")

    fun find(
        track: String,
        id: String,
        requestedLanguage: String?,
        browserLanguages: List<String>,
        preview: Boolean = false,
    ): TheoryView? {
        val course = courses.find(track) ?: return null
        val entry = catalog.lessons(track, preview).firstOrNull { it.lesson.id == id } ?: return null
        val language = requestedLanguage?.takeIf { it in languages }
            ?: browserLanguages.firstOrNull { it in languages } ?: "uk"
        if (language !in entry.course.languages) return ChooseTheoryLanguage("/courses/$track?lang=$language")
        val prefix = if (preview) "/preview" else ""
        val links = entry.course.languages.map {
            LanguageLink(it, languages.getValue(it), "$prefix/courses/$track/lessons/$id/theory?lang=$it", it == language)
        }
        return TheoryPage(
            track, language, entry.lesson.title.getValue(language), course.title.getValue(language),
            entry.module.title.getValue(language), entry.lesson.estimatedMinutes,
            "/courses/$track?lang=$language#${entry.module.id}", links,
            RawString(markdown.render(catalog.text(entry, language))), preview,
            if (practice.postings(entry, preview).isNotEmpty() && practice.accounts(entry, preview) != null)
                "$prefix/courses/$track/lessons/$id/practice?lang=$language" else null,
        )
    }
}
