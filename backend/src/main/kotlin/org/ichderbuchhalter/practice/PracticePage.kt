package org.ichderbuchhalter.practice

import io.quarkus.qute.RawString
import org.ichderbuchhalter.course.LanguageLink

sealed interface PracticeView
data class PracticeLanguageChoice(val url: String) : PracticeView

data class PracticePage(
    val track: String,
    val language: String,
    val title: String,
    val courseTitle: String,
    val moduleTitle: String,
    val contentsUrl: String,
    val theoryUrl: String,
    val courseLanguages: List<LanguageLink>,
    val preview: Boolean,
    val exercises: List<PracticeExercise>,
    val models: RawString,
) : PracticeView

data class PracticeExercise(val title: String, val prompt: RawString)
