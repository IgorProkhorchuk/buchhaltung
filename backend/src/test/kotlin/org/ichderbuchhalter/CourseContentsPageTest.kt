package org.ichderbuchhalter

import io.quarkus.test.junit.QuarkusTest
import io.restassured.RestAssured.given
import io.restassured.http.ContentType
import io.restassured.path.xml.XmlPath
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

@QuarkusTest
class CourseContentsPageTest {

    @ParameterizedTest(name = "{0} course contents in {1}")
    @CsvSource(
        "de, uk, Бухгалтерський облік Німеччини",
        "de, de, Deutsche Buchhaltung",
        "ua, uk, Бухгалтерський облік України",
        "ua, de, Ukrainische Buchhaltung",
        "ua, en, Ukrainian accounting",
    )
    fun supportedLanguageShowsTheSelectedCourseAndDetailedModules(
        track: String,
        language: String,
        title: String,
    ) {
        val page = contents(track, language)
        val prefix = track.uppercase()
        val otherPrefix = if (track == "de") "UA" else "DE"
        val moduleOrder = listOf(1, 2, 8, 9, 3, 6, 5, 4, 10, 7) + (11..22)
        val moduleIds = moduleOrder.map { "$prefix-M$it" }

        assertThat(page.getString("html.@lang")).isEqualTo(language)
        assertThat(page.getString("**.find { it.name() == 'h1' }.text()")).isEqualTo(title)
        assertThat(page.getList<String>(
            "**.findAll { it.@id.text().startsWith('$prefix-M') }.@id",
        )).containsExactlyElementsOf(moduleIds)
        assertThat(page.getList<String>(
            "**.findAll { it.@id.text().startsWith('$otherPrefix-M') }.@id",
        ))
            .describedAs("The selected course must not contain modules from the other accounting system")
            .isEmpty()

        moduleIds.forEach { moduleId ->
            val topics = page.getList<String>(
                "**.find { it.@id == '$moduleId' }.depthFirst()" +
                    ".findAll { it.name() == 'li' }.collect { it.text() }",
            )
            assertThat(topics)
                .describedAs("%s must list non-blank learning topics", moduleId)
                .isNotEmpty()
                .allSatisfy { topic -> assertThat(topic).isNotBlank() }
        }
    }

    @Test
    fun germanContentsExplainsJournalEntriesAndLinksToPrerequisiteModules() {
        val page = contents("de", "uk")
        val journalTopics = page.getString("**.find { it.@id == 'DE-M3' }.text()").lowercase()
        val prerequisites = page.getList<String>(
            "**.find { it.@id == 'DE-M7' }.depthFirst().findAll { it.name() == 'a' }.@href",
        )

        assertThat(journalTopics).contains("дебет", "кредит")
        assertThat(prerequisites).contains("#DE-M5", "#DE-M6")
    }

    @ParameterizedTest
    @CsvSource("de", "ua")
    fun unfinishedCourseShowsPreparationStatusWithoutLinksToUnpublishedLessons(track: String) {
        val page = contents(track, "uk")
        val links = page.getList<String>("**.findAll { it.name() == 'a' }.@href")
        val text = page.getString("html.body.text()")

        assertThat(text).contains("Матеріали готуються")
        assertThat(links).noneMatch { it.contains("/lessons/") || it.contains("de-m3-l1") }
        assertThat(links)
            .describedAs("Readers must be able to choose another course")
            .contains("/?lang=uk#courses")
    }

    @Test
    fun germanCourseInEnglishOffersSupportedLanguagesWithoutAnEnglishSyllabus() {
        val page = contents("de", "en")
        val links = page.getList<String>("**.findAll { it.name() == 'a' }.@href")

        assertThat(page.getString("html.@lang")).isEqualTo("en")
        assertThat(links).contains("/courses/de?lang=uk", "/courses/de?lang=de")
        assertThat(page.getList<String>(
            "**.findAll { it.@id.text().startsWith('DE-M') }.@id",
        ))
            .describedAs("The German course must not silently switch to an unsupported teaching language")
            .isEmpty()
    }

    @Test
    fun unknownAccountingTrackReturnsNotFound() {
        given()
            .queryParam("lang", "uk")
            .`when`().get("/courses/unknown")
            .then().statusCode(404)
    }

    private fun contents(track: String, language: String): XmlPath = given()
        .queryParam("lang", language)
        .`when`().get("/courses/$track")
        .then()
        .statusCode(200)
        .contentType(ContentType.HTML)
        .extract().response().htmlPath()
}
