package org.ichderbuchhalter.theory

import io.quarkus.test.junit.QuarkusTest
import io.quarkus.test.junit.TestProfile
import io.restassured.RestAssured.given
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource

@QuarkusTest
@TestProfile(TheoryContentProfile::class)
class TheoryContentDeliveryTest {
    @ParameterizedTest
    @CsvSource("uk, Опублікована тестова тема, Published uk v1", "de, Veröffentlichtes Testthema, Published de v1")
    fun catalogueSelectsThePublishedRevisionAndRequestedTranslation(
        language: String,
        title: String,
        paragraph: String,
    ) {
        val response = given()
            .queryParam("lang", language)
            .`when`().get("/courses/de/lessons/fixture-topic/theory")

        assertThat(response.statusCode).isEqualTo(200)
        assertThat(response.contentType).startsWith("text/html")
        val page = response.htmlPath()
        assertThat(page.getString("html.@lang")).isEqualTo(language)
        assertThat(page.getString("**.find { it.name() == 'h1' }.text()")).isEqualTo(title)
        assertThat(page.getString("html.body.text()")).contains(paragraph).doesNotContain("UNRELEASED")
        assertThat(page.getList<String>("**.findAll { it.name() == 'strong' }.collect { it.text() }"))
            .contains("Important")
        assertThat(page.getList<String>("**.findAll { it.name() == 'td' }.collect { it.text() }"))
            .contains("Fixture asset", "100.00")
    }

    @ParameterizedTest
    @ValueSource(strings = ["draft-topic", "unreviewed-translation"])
    fun publicDeliveryDoesNotExposeUnverifiedMaterial(lesson: String) {
        val response = given()
            .queryParam("lang", "uk")
            .`when`().get("/courses/de/lessons/$lesson/theory")

        assertThat(response.statusCode).isEqualTo(404)
        assertThat(response.body.asString()).doesNotContain("UNRELEASED")
    }

    @Test
    fun aQueryParameterCannotPublishADraft() {
        val response = given()
            .queryParam("lang", "uk")
            .queryParam("preview", true)
            .`when`().get("/courses/de/lessons/draft-topic/theory")

        assertThat(response.statusCode).isEqualTo(404)
        assertThat(response.body.asString()).doesNotContain("UNRELEASED")
    }

    @ParameterizedTest
    @CsvSource("de, missing-topic", "ua, fixture-topic")
    fun unknownTopicOrDifferentTrackReturnsNotFound(track: String, lesson: String) {
        val response = given()
            .queryParam("lang", "uk")
            .`when`().get("/courses/$track/lessons/$lesson/theory")

        assertThat(response.statusCode).isEqualTo(404)
    }
}
