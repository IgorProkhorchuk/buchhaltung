package org.ichderbuchhalter.generation

import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.io.path.readText

class ExerciseRevisionArchiveTest {
    @TempDir
    lateinit var directory: Path

    @Test
    fun publicationArchivesOneBilingualExerciseWithItsReferenceRulesAndAccountContext() {
        val fixture = ExerciseRevisionFixture(directory)
        fixture.lesson.generate()
        val revision = fixture.revision()

        val snapshot = fixture.snapshot(fixture.lesson.source, revision)

        assertThat(snapshot.getValue("track_id").jsonPrimitive.content).isEqualTo("DE")
        assertThat(snapshot.getValue("lesson_id").jsonPrimitive.content).isEqualTo("first")
        assertThat(snapshot.getValue("plan_id").jsonPrimitive.content).isEqualTo("TEST-DE")
        assertThat(snapshot.getValue("accounts")).isEqualTo(fixture.lesson.model().getValue("accounts"))
        val exercise = snapshot.getValue("exercise").jsonObject
        val current = fixture.lesson.model().getValue("exercise").jsonObject
        listOf("id", "type", "revision", "specification").forEach { key ->
            assertThat(exercise.getValue(key)).describedAs("Archived $key").isEqualTo(current.getValue(key))
        }
        listOf("de", "uk").forEach { language ->
            val translated = fixture.lesson.model(language).getValue("exercise").jsonObject
            listOf("title", "prompt", "solution_explanation").forEach { key ->
                assertThat(exercise.getValue(key).jsonObject.getValue(language))
                    .isEqualTo(translated.getValue(key).jsonObject.getValue(language))
            }
            val hint = exercise.getValue("hints").jsonArray.single().jsonObject
            assertThat(hint.getValue("id").jsonPrimitive.content).isEqualTo("hint-1")
            assertThat(hint.getValue("text").jsonObject.getValue(language).jsonPrimitive.content)
                .isEqualTo("HINT-$language")
            val feedback = exercise.getValue("feedback").jsonObject.getValue("wrong_amount").jsonObject
            assertThat(feedback.getValue(language).jsonPrimitive.content).isEqualTo("AMOUNT-$language")
        }
        assertThat(fixture.snapshot(fixture.lesson.output, revision)).isEqualTo(snapshot)
        assertThat(fixture.archiveFiles(fixture.lesson.source)).hasSize(1)
    }

    @Test
    fun changingTheReferenceCreatesANewAddressWhilePreservingTheOriginalSnapshotByteForByte() {
        val fixture = ExerciseRevisionFixture(directory)
        fixture.lesson.generate()
        val oldRevision = fixture.revision()
        val oldModel = fixture.lesson.model().getValue("exercise").jsonObject
        fixture.snapshot(fixture.lesson.source, oldRevision)
        val original = fixture.archive(fixture.lesson.source, oldRevision).readText()
        fixture.changeAmount("700.00")

        fixture.lesson.generate()

        val newRevision = fixture.revision()
        assertThat(newRevision).isNotEqualTo(oldRevision)
        val latest = fixture.snapshot(fixture.lesson.output, newRevision).getValue("exercise").jsonObject
        assertThat(latest.getValue("id")).isEqualTo(oldModel.getValue("id"))
        assertThat(latest.getValue("specification"))
            .isEqualTo(fixture.lesson.model().getValue("exercise").jsonObject.getValue("specification"))
            .isNotEqualTo(oldModel.getValue("specification"))
        listOf(fixture.lesson.source, fixture.lesson.output).forEach { root ->
            assertThat(fixture.archive(root, oldRevision).readText()).isEqualTo(original)
            assertThat(fixture.snapshot(root, oldRevision).getValue("exercise").jsonObject.getValue("specification"))
                .isEqualTo(oldModel.getValue("specification"))
        }
        assertThat(fixture.archiveFiles(fixture.lesson.source)).hasSize(2)
    }

    @Test
    fun aFreshBuildFromOnlyTheSourceCheckoutIncludesBothOldAndCurrentRevisions() {
        val fixture = ExerciseRevisionFixture(directory)
        fixture.lesson.generate()
        val oldRevision = fixture.revision()
        fixture.snapshot(fixture.lesson.source, oldRevision)
        fixture.changeAmount("700.00")
        fixture.lesson.generate()
        val currentRevision = fixture.revision()

        val freshOutput = fixture.buildFromSourceCheckout(directory.resolve("fresh-checkout"))

        listOf(oldRevision, currentRevision).forEach { revision ->
            assertThat(fixture.snapshot(freshOutput, revision))
                .isEqualTo(fixture.snapshot(fixture.lesson.source, revision))
        }
        assertThat(fixture.archiveFiles(freshOutput)).hasSize(2)
    }

    @Test
    fun rebuildingUnchangedSourcesKeepsTheSameAddressAndDoesNotChangeOrDuplicateSnapshots() {
        val fixture = ExerciseRevisionFixture(directory)
        fixture.lesson.generate()
        fixture.snapshot(fixture.lesson.source, fixture.revision())
        val before = fixture.archiveFiles(fixture.lesson.source)
        val revision = fixture.revision()

        fixture.lesson.generate()

        assertThat(fixture.revision()).isEqualTo(revision)
        assertThat(fixture.archiveFiles(fixture.lesson.source)).isEqualTo(before)
        assertThat(fixture.archiveFiles(fixture.lesson.output)).isEqualTo(before)
    }

    @Test
    fun previewOfAnUnreviewedExerciseDoesNotCreateAnArchiveInSourcesOrPublicArtifacts() {
        val fixture = ExerciseRevisionFixture(directory)
        fixture.draft()

        fixture.lesson.generate(preview = true)

        assertThat(fixture.lesson.page("practice", preview = true)).exists()
        assertThat(fixture.archiveFiles(fixture.lesson.source)).isEmpty()
        assertThat(fixture.archiveFiles(fixture.lesson.output)).isEmpty()
    }

    @Test
    fun returningTheCurrentExerciseToDraftKeepsItsPublishedRevisionInTheNextCleanBuild() {
        val fixture = ExerciseRevisionFixture(directory)
        fixture.lesson.generate()
        val published = fixture.revision()
        val original = fixture.snapshot(fixture.lesson.source, published)
        fixture.changeAmount("700.00")
        fixture.draft()

        val freshOutput = fixture.buildFromSourceCheckout(directory.resolve("fresh-checkout"))

        assertThat(fixture.snapshot(freshOutput, published)).isEqualTo(original)
        assertThat(fixture.archiveFiles(freshOutput)).hasSize(1)
        assertThat(freshOutput.resolve("courses/de/uk/first/practice/index.html")).doesNotExist()
    }

    @Test
    fun failedValidationLeavesBothTheGitArchiveAndThePreviousPublishedArtifactsUnchanged() {
        val fixture = ExerciseRevisionFixture(directory)
        fixture.lesson.generate()
        fixture.snapshot(fixture.lesson.source, fixture.revision())
        val archive = fixture.archiveFiles(fixture.lesson.source)
        val practice = fixture.lesson.page("practice").readText()
        listOf("de", "uk").forEach { language ->
            fixture.lesson.change("practice", language) {
                it.replaceFirst("сума: \"600.00\"", "сума: \"500.00\"")
            }
        }

        assertThatThrownBy { fixture.lesson.generate() }.hasMessageContaining("Суми еталона не збігаються")

        assertThat(fixture.archiveFiles(fixture.lesson.source)).isEqualTo(archive)
        assertThat(fixture.archiveFiles(fixture.lesson.output)).isEqualTo(archive)
        assertThat(fixture.lesson.page("practice").readText()).isEqualTo(practice)
    }
}
