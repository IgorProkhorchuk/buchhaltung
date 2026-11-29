package org.ichderbuchhalter

import io.quarkus.test.junit.QuarkusTest
import io.restassured.RestAssured.given
import io.restassured.http.ContentType
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

@QuarkusTest
class HomeCourseNavigationTest {

    @ParameterizedTest
    @CsvSource("de", "ua")
    fun courseCardLinksToItsOwnContentsPageWithoutRequiringJavaScript(track: String) {
        val page = given()
            .`when`().get("/")
            .then()
            .statusCode(200)
            .contentType(ContentType.HTML)
            .extract().response().htmlPath()

        val links = page.getList<String>(
            "**.findAll { it.name() == 'a' && it.@href == '/courses/$track?lang=uk' }" +
                ".collect { it.text() }",
        )
        assertThat(links)
            .describedAs("The %s course needs a labelled link to its contents", track)
            .anyMatch { it.isNotBlank() }
    }
}
