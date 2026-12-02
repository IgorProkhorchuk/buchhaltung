package org.ichderbuchhalter

import io.quarkus.test.junit.QuarkusTest
import io.restassured.RestAssured.given
import io.restassured.http.ContentType
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

@QuarkusTest
class CourseContentsPageTest {
    @ParameterizedTest
    @CsvSource("de, uk", "de, de", "ua, uk", "ua, de", "ua, en")
    fun legacyCourseLinksSelectTheRequestedGeneratedLanguage(track: String, language: String) {
        val response = given().redirects().follow(false)
            .queryParam("lang", language).`when`().get("/courses/$track")

        assertThat(response.statusCode).isEqualTo(303)
        assertThat(response.header("Location")).endsWith("/courses/$track/$language/contents/")
        val page = given().`when`().get("/courses/$track/$language/contents/")
            .then().statusCode(200).contentType(ContentType.HTML).extract().response().htmlPath()
        assertThat(page.getString("html.@lang")).isEqualTo(language)
        assertThat(page.getString("**.find { it.name() == 'h1' }.text()")).isNotBlank()
    }

    @Test
    fun germanCourseInEnglishOffersSupportedLanguagesWithoutAnEnglishSyllabus() {
        val page = given().queryParam("lang", "en").`when`().get("/courses/de")
            .then().statusCode(200).extract().response().htmlPath()
        val links = page.getList<String>("**.findAll { it.name() == 'a' }.@href")

        assertThat(page.getString("html.@lang")).isEqualTo("en")
        assertThat(links).contains("/courses/de/uk/contents/", "/courses/de/de/contents/")
        assertThat(page.getList<String>(
            "**.findAll { it.@class.text() == 'syllabus-module' }.collect { it.text() }",
        )).isEmpty()
    }

    @Test
    fun unknownAccountingTrackReturnsNotFound() {
        given().queryParam("lang", "uk").`when`().get("/courses/unknown").then().statusCode(404)
    }
}
