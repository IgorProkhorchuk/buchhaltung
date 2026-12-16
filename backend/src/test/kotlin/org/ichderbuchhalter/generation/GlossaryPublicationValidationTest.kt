package org.ichderbuchhalter.generation

import kotlinx.serialization.json.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource
import java.nio.file.Path
import kotlin.io.path.deleteExisting

class GlossaryPublicationValidationTest {
    @TempDir
    lateinit var directory: Path

    @ParameterizedTest
    @ValueSource(strings = ["theory", "practice"])
    fun unknownTermIdsAreRejectedWithTheReferringSourceBeforePublication(kind: String) {
        val fixture = GlossaryContentFixture(directory)

        fixture.assertRejected("first/$kind.uk.md") {
            fixture.lesson.change(kind, "uk") { it.replace("glossary:de-transit", "glossary:missing-term") }
        }
    }

    @Test
    fun aReferencedGlossaryMustExist() {
        val fixture = GlossaryContentFixture(directory)

        fixture.assertRejected("glossary.json") { fixture.glossary.deleteExisting() }
    }

    @ParameterizedTest
    @CsvSource(
        "names, de", "names, uk", "definitions, de", "definitions, uk",
        "examples, de", "examples, uk", "difference_explanation, de", "difference_explanation, uk",
    )
    fun everyRequiredTranslationMustExistIncludingWarningsAboutSystemDifferences(field: String, language: String) {
        val fixture = GlossaryContentFixture(directory)

        fixture.assertRejected(field) {
            fixture.changeTerm { JsonObject(it + (field to JsonObject(it.getValue(field).jsonObject - language))) }
        }
    }

    @ParameterizedTest
    @ValueSource(strings = ["draft", "in_review", "deprecated"])
    fun anUnverifiedGlossaryCannotBePublishedThroughAVerifiedLesson(status: String) {
        val fixture = GlossaryContentFixture(directory)

        fixture.assertRejected("glossary.json") {
            fixture.changeGlossary { JsonObject(it + ("review_status" to JsonPrimitive(status))) }
        }
    }

    @ParameterizedTest
    @ValueSource(strings = ["wrong-track", "duplicate-id", "wrong-original-language"])
    fun termsMustHaveUnambiguousIdsAndBelongToTheirAccountingSystem(defect: String) {
        val fixture = GlossaryContentFixture(directory)

        fixture.assertRejected("glossary.json") {
            when (defect) {
                "wrong-track" -> fixture.changeGlossary { JsonObject(it + ("track_id" to JsonPrimitive("UA"))) }
                "duplicate-id" -> fixture.changeGlossary {
                    val terms = it.getValue("terms").jsonArray
                    JsonObject(it + ("terms" to JsonArray(terms + terms)))
                }
                else -> fixture.changeTerm { JsonObject(it + ("original_language" to JsonPrimitive("uk"))) }
            }
        }
    }
}
