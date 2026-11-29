package org.ichderbuchhalter.theory

import io.quarkus.qute.RawString
import org.ichderbuchhalter.course.LanguageLink

sealed interface TheoryView

data class ChooseTheoryLanguage(val url: String) : TheoryView

data class TheoryPage(
    val track: String,
    val language: String,
    val title: String,
    val courseTitle: String,
    val moduleTitle: String,
    val estimatedMinutes: Int,
    val contentsUrl: String,
    val courseLanguages: List<LanguageLink>,
    val theoryHtml: RawString,
    val preview: Boolean,
    val practiceUrl: String? = null,
) : TheoryView
