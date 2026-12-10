package org.ichderbuchhalter.generation

import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class ExerciseHelpContractTest {
    @TempDir
    lateinit var directory: Path

    @Test
    fun authoredHintsSolutionAndErrorCodesReachTheTrainerInTheirOwnLanguage() {
        val fixture = lessonWithHelp()
        fixture.generate()

        listOf("uk", "de").forEach { language ->
            val exercise = fixture.model(language).getValue("exercise").jsonObject
            assertThat(exercise).describedAs("The trainer needs ordered author hints, not only the reference")
                .containsKeys("hints", "solution_explanation", "feedback")
            val hints = exercise.getValue("hints").jsonArray.map { it.jsonObject }
            assertThat(hints.map { it.getValue("id").jsonPrimitive.content }).containsExactly("hint-1", "hint-2")
            assertThat(hints.map { it.getValue("text").jsonObject.getValue(language).jsonPrimitive.content })
                .containsExactly("FIRST-HINT-$language", "SECOND-HINT-$language")
            assertThat(exercise.getValue("solution_explanation").jsonObject.getValue(language).jsonPrimitive.content)
                .isEqualTo("SOLUTION-$language")
            val feedback = exercise.getValue("feedback").jsonObject
            assertThat(feedback.keys).containsExactlyInAnyOrder("wrong_amount", "incorrect")
            assertThat(feedback.getValue("wrong_amount").jsonObject.getValue(language).jsonPrimitive.content)
                .isEqualTo("AMOUNT-EXPLANATION-$language")
            assertThat(feedback.getValue("incorrect").jsonObject.getValue(language).jsonPrimitive.content)
                .isEqualTo("GENERAL-EXPLANATION-$language")
        }
    }

    @Test
    fun translationsPreserveHintIdsAndExerciseRevisionWhileChangingTheirText() {
        val fixture = lessonWithHelp()
        fixture.generate()
        val uk = fixture.model("uk").getValue("exercise").jsonObject
        val de = fixture.model("de").getValue("exercise").jsonObject

        assertThat(uk).containsKey("hints")
        assertThat(de).containsKey("hints")
        assertThat(de.getValue("id")).isEqualTo(uk.getValue("id"))
        assertThat(de.getValue("revision")).isEqualTo(uk.getValue("revision"))
        val ukHints = uk.getValue("hints").jsonArray.map { it.jsonObject }
        val deHints = de.getValue("hints").jsonArray.map { it.jsonObject }
        assertThat(deHints.map { it.getValue("id") }).containsExactlyElementsOf(ukHints.map { it.getValue("id") })
        assertThat(deHints.first().getValue("text").jsonObject.getValue("de").jsonPrimitive.content)
            .isNotEqualTo(ukHints.first().getValue("text").jsonObject.getValue("uk").jsonPrimitive.content)
    }

    @Test
    fun theDocumentedSingleHintFieldBecomesOneAddressableHint() {
        val fixture = lessonWithHelp(singleHint = true)
        fixture.generate()
        val exercise = fixture.model().getValue("exercise").jsonObject

        assertThat(exercise).containsKey("hints")
        val hints = exercise.getValue("hints").jsonArray
        assertThat(hints).hasSize(1)
        assertThat(hints.single().jsonObject.getValue("id").jsonPrimitive.content).isEqualTo("hint-1")
        assertThat(hints.single().jsonObject.getValue("text").jsonObject.getValue("uk").jsonPrimitive.content)
            .isEqualTo("FIRST-HINT-uk")
    }

    private fun lessonWithHelp(singleHint: Boolean = false): SplitLessonFixture {
        val fixture = SplitLessonFixture(directory)
        listOf("uk", "de").forEach { language ->
            val hints = if (singleHint) "підказка: FIRST-HINT-$language" else
                "підказки:\n  - FIRST-HINT-$language\n  - SECOND-HINT-$language"
            fixture.change("practice", language) { source ->
                source.substringBeforeLast("```") + hints + "\n" + """
                    пояснення: SOLUTION-$language
                    помилки:
                      wrong_amount: AMOUNT-EXPLANATION-$language
                      incorrect: GENERAL-EXPLANATION-$language
                """.trimIndent() + "\n```\n"
            }
        }
        return fixture
    }
}
