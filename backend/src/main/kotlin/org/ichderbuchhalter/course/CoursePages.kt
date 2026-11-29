package org.ichderbuchhalter.course

import jakarta.enterprise.context.ApplicationScoped
import org.ichderbuchhalter.theory.TheoryCatalog

@ApplicationScoped
class CoursePages(private val catalog: CourseCatalog, private val theories: TheoryCatalog) {
    private val languageNames = linkedMapOf("uk" to "Українська", "de" to "Deutsch", "en" to "English")

    fun find(track: String, requestedLanguage: String?, browserLanguages: List<String>): CoursePage? {
        val outline = catalog.find(track) ?: return null
        val language = requestedLanguage?.takeIf { it in languageNames }
            ?: browserLanguages.firstOrNull { it in languageNames } ?: "uk"
        val links = languageNames.map { (code, name) ->
            LanguageLink(code, name, "/courses/$track?lang=$code", code == language)
        }
        return CoursePage(
            track, language, outline.title.getValue(language), outline.description.getValue(language),
            links, links.filter { it.code in outline.languages },
            if (language in outline.languages) modules(outline, language) else emptyList(),
        )
    }

    private fun modules(outline: CourseOutline, language: String): List<ModulePage> {
        val titles = outline.modules.associate { it.id to it.translations.getValue(language).title }
        val lessons = theories.lessons(outline.track).groupBy { it.module.id }
        return outline.modules.mapIndexed { index, module ->
            val translation = module.translations.getValue(language)
            ModulePage(
                module.id, (index + 1).toString().padStart(2, '0'), module.level,
                translation.title, translation.summary, translation.topics,
                module.prerequisites.map { ModuleLink(it, titles.getValue(it)) },
                lessons[module.id].orEmpty().map {
                    LessonLink(
                        it.lesson.title.getValue(language),
                        "/courses/${outline.track}/lessons/${it.lesson.id}/theory?lang=$language",
                    )
                },
            )
        }
    }
}
