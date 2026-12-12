package org.ichderbuchhalter.generation

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.nio.file.Path
import kotlin.io.path.readText

class LinkedPostingGenerationContractTest {
    @TempDir
    lateinit var directory: Path

    @ParameterizedTest
    @ValueSource(strings = ["fixed", "unordered"])
    fun independentStepsReachTheTrainerAsOneTypeFourExerciseWithExplicitChronology(chronology: String) {
        val fixture = LinkedPostingContentFixture(directory)
        fixture.author(chronology)

        fixture.lesson.generate()

        val exercise = fixture.exercise()
        assertThat(exercise.getValue("type").jsonPrimitive.content).isEqualTo("4")
        assertThat(exercise.getValue("id").jsonPrimitive.content).isEqualTo("first-ex1")
        val specification = fixture.specification()
        assertThat(specification.getValue("chronology").jsonPrimitive.content).isEqualTo(chronology)
        assertThat(specification.getValue("follow_through").jsonPrimitive.content).isEqualTo("none")
        assertThat(specification.getValue("scoring").jsonObject.getValue("policy").jsonPrimitive.content)
            .isEqualTo("sum_children")
        val steps = specification.getValue("steps").jsonArray.map { it.jsonObject }
        assertThat(steps.map { it.getValue("id").jsonPrimitive.content }).containsExactly("cash-out", "bank-in")
        assertThat(rows(steps[0].getValue("posting").jsonObject)).containsExactly(
            listOf("synthetic-a", "debit", "2000.00"), listOf("synthetic-b", "credit", "2000.00"),
        )
        assertThat(rows(steps[1].getValue("posting").jsonObject)).containsExactly(
            listOf("synthetic-b", "debit", "2000.00"), listOf("synthetic-a", "credit", "2000.00"),
        )
        steps.forEach { step ->
            val posting = step.getValue("posting").jsonObject
            assertThat(posting.getValue("allowed_account_ids").jsonArray.map { it.jsonPrimitive.content })
                .containsExactlyInAnyOrder("synthetic-a", "synthetic-b", "synthetic-c")
            assertThat(posting.getValue("duplicate_policy").jsonPrimitive.content).isEqualTo("reject")
            val scoring = posting.getValue("scoring").jsonObject
            assertThat(scoring.getValue("policy").jsonPrimitive.content).isEqualTo("posting_components")
            assertThat(scoring.getValue("account_points").jsonPrimitive.content).isEqualTo("1")
            assertThat(scoring.getValue("amount_points").jsonPrimitive.content).isEqualTo("1")
        }
        assertThat(fixture.lesson.model().getValue("accounts").jsonObject.getValue("accounts").jsonArray).hasSize(3)
    }

    @Test
    fun translationsKeepStepIdentityAndReferencesWhileLocalizingHelpAndPrompts() {
        val fixture = LinkedPostingContentFixture(directory)
        fixture.author()

        fixture.lesson.generate()

        val uk = fixture.exercise("uk")
        val de = fixture.exercise("de")
        listOf("id", "revision", "specification").forEach { assertThat(de.getValue(it)).isEqualTo(uk.getValue(it)) }
        assertThat(uk.getValue("prompt").jsonObject.getValue("uk").jsonPrimitive.content)
            .isEqualTo("Відобрази два етапи окремо.")
        assertThat(de.getValue("prompt").jsonObject.getValue("de").jsonPrimitive.content)
            .isEqualTo("Buche die zwei Schritte getrennt.")
        listOf("uk", "de").forEach { language ->
            val exercise = fixture.exercise(language)
            assertThat(exercise.getValue("solution_explanation").jsonObject.getValue(language).jsonPrimitive.content)
                .isEqualTo("SOLUTION-$language")
            assertThat(exercise.getValue("feedback").jsonObject.getValue("missing_step").jsonObject
                .getValue(language).jsonPrimitive.content).isEqualTo("MISSING-STEP-$language")
            assertThat(exercise.getValue("hints").jsonArray).hasSize(1)
        }
    }

    @Test
    fun nestedPostingOptionsKeepAlternativesDuplicatesAndToleranceWithinTheirOwnStep() {
        val fixture = LinkedPostingContentFixture(directory)
        val first = LinkedPostingContentFixture.firstStep + "\n" + """
              дублікати: aggregate
              допуск: "0.01"
              альтернативні_еталони:
                - дебет:
                    - рахунок: "3030"
                      сума: "2000.00"
                  кредит:
                    - рахунок: "2020"
                      сума: "2000.00"
        """.trimIndent().prependIndent("    ")
        fixture.author(steps = first + "\n" + LinkedPostingContentFixture.secondStep)

        fixture.lesson.generate()

        val steps = fixture.specification().getValue("steps").jsonArray.map { it.jsonObject.getValue("posting").jsonObject }
        assertThat(steps[0].getValue("references").jsonArray).hasSize(2)
        assertThat(steps[0].getValue("references").jsonArray[1].jsonObject.getValue("rows").jsonArray[0]
            .jsonObject.getValue("account_id").jsonPrimitive.content).isEqualTo("synthetic-c")
        assertThat(steps[0].getValue("duplicate_policy").jsonPrimitive.content).isEqualTo("aggregate")
        assertThat(steps[0].getValue("numeric_policy").jsonObject.getValue("tolerance").jsonPrimitive.content)
            .isEqualTo("0.01")
        assertThat(steps[1].getValue("references").jsonArray).hasSize(1)
        assertThat(steps[1].getValue("duplicate_policy").jsonPrimitive.content).isEqualTo("reject")
        assertThat(steps[1]["numeric_policy"]).isNull()
    }

    @Test
    fun publishedLinkedExerciseArchivesBothLanguagesAndItsAccountContext() {
        val fixture = LinkedPostingContentFixture(directory)
        fixture.author()

        fixture.lesson.generate()

        val revision = fixture.revisions.revision()
        listOf(fixture.lesson.source, fixture.lesson.output).forEach { root ->
            val snapshot = fixture.revisions.snapshot(root, revision)
            val exercise = snapshot.getValue("exercise").jsonObject
            assertThat(exercise.getValue("type").jsonPrimitive.content).isEqualTo("4")
            assertThat(exercise.getValue("specification")).isEqualTo(fixture.specification())
            assertThat(exercise.getValue("prompt").jsonObject.keys).containsExactlyInAnyOrder("de", "uk")
            assertThat(snapshot.getValue("accounts")).isEqualTo(fixture.lesson.model().getValue("accounts"))
        }
    }

    @Test
    fun draftLinkedExerciseIsAvailableOnlyInPreviewAndCreatesNoPublishedSnapshot() {
        val fixture = LinkedPostingContentFixture(directory)
        fixture.author()
        fixture.revisions.draft()

        fixture.lesson.generate(preview = true)

        listOf("de", "uk").forEach { language ->
            assertThat(fixture.lesson.output.resolve("preview/courses/de/$language/first/practice/index.html").readText())
                .contains("cash-out", "bank-in", "sum_children")
            assertThat(fixture.lesson.page("practice", language)).doesNotExist()
        }
        assertThat(fixture.revisions.archiveFiles(fixture.lesson.source)).isEmpty()
        assertThat(fixture.revisions.archiveFiles(fixture.lesson.output)).isEmpty()
    }

    private fun rows(posting: JsonObject): List<List<String>> =
        posting.getValue("references").jsonArray[0].jsonObject.getValue("rows").jsonArray.map { row ->
            listOf("account_id", "side", "amount").map { row.jsonObject.getValue(it).jsonPrimitive.content }
        }
}
