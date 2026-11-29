package org.ichderbuchhalter.course

data class CoursePage(
    val track: String,
    val language: String,
    val title: String,
    val description: String,
    val siteLanguages: List<LanguageLink>,
    val courseLanguages: List<LanguageLink>,
    val modules: List<ModulePage>,
) {
    val supported: Boolean get() = courseLanguages.any { it.code == language }
}

data class LanguageLink(val code: String, val name: String, val url: String, val current: Boolean)

data class ModulePage(
    val id: String,
    val number: String,
    val level: Int,
    val title: String,
    val summary: String,
    val topics: List<String>,
    val prerequisites: List<ModuleLink>,
    val lessons: List<LessonLink>,
)

data class ModuleLink(val id: String, val title: String)

data class LessonLink(val title: String, val url: String)
