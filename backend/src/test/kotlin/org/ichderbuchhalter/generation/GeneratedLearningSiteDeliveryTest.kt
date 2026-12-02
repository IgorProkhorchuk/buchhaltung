package org.ichderbuchhalter.generation

import io.quarkus.test.junit.QuarkusTest
import io.quarkus.test.junit.QuarkusTestProfile
import io.quarkus.test.junit.TestProfile
import io.restassured.RestAssured.given
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

class NoRuntimeContentProfile : QuarkusTestProfile {
    override fun getConfigOverrides(): Map<String, String> = mapOf(
        "learning.content-root" to "build/no-runtime-markdown-source",
    )
}

@QuarkusTest
@TestProfile(NoRuntimeContentProfile::class)
class GeneratedLearningSiteDeliveryTest {
    @ParameterizedTest
    @ValueSource(strings = ["contents", "first/theory", "first/practice"])
    fun generatedHtmlIsServedWithoutReadingAnAuthoringCatalogue(page: String) {
        val response = given().`when`().get("/courses/de/uk/$page/")

        assertThat(response.statusCode).isEqualTo(200)
        assertThat(response.contentType).startsWith("text/html")
        assertThat(response.body.asString())
            .isEqualTo(GeneratedSite.source("/courses/de/uk/$page/index.html"))
    }
}
