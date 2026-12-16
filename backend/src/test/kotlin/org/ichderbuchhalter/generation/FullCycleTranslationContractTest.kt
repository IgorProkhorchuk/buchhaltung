package org.ichderbuchhalter.generation

import kotlinx.serialization.json.*
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.nio.file.Path

class FullCycleTranslationContractTest {
    @TempDir
    lateinit var directory: Path

    @ParameterizedTest
    @ValueSource(strings = ["operation-id", "operation-order", "posting-policy", "required-closure", "balanced-revision"])
    fun individuallyValidTranslationsCannotPublishDifferentAccountingContracts(case: String) {
        val fixture = FullCycleContentFixture(directory)
        fixture.lesson.generate()
        val publication = fixture.publication()
        val archive = fixture.revisions.archiveFiles(fixture.lesson.source)
        val source = FullCycleContentFixture.closedCycle()
        fixture.author(source)
        fixture.author(differentSpecification(source, case), language = "uk")

        assertThatThrownBy { fixture.lesson.generate() }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("first").hasMessageContaining("переклад")

        assertThat(fixture.publication()).isEqualTo(publication)
        assertThat(fixture.revisions.archiveFiles(fixture.lesson.source)).isEqualTo(archive)
        assertThat(fixture.revisions.archiveFiles(fixture.lesson.output)).isEqualTo(archive)
    }

    private fun differentSpecification(source: JsonObject, case: String): JsonObject {
        val operations = source.getValue("operations").jsonArray.toMutableList()
        return when (case) {
            "operation-id" -> {
                operations[0] = JsonObject(operations[0].jsonObject + ("id" to JsonPrimitive("other-document")))
                JsonObject(source + ("operations" to JsonArray(operations)))
            }
            "operation-order" -> JsonObject(source + ("operations" to JsonArray(operations.reversed())))
            "posting-policy" -> {
                val operation = operations[0].jsonObject
                val posting = JsonObject(operation.getValue("posting").jsonObject + ("дублікати" to JsonPrimitive("aggregate")))
                operations[0] = JsonObject(operation + ("posting" to posting))
                JsonObject(source + ("operations" to JsonArray(operations)))
            }
            "required-closure" -> JsonObject(source + ("must_close_account_ids" to JsonArray(emptyList())))
            "balanced-revision" -> FullCycleContentFixture.sourceSpecification
            else -> error("Unknown translation defect: $case")
        }
    }
}
