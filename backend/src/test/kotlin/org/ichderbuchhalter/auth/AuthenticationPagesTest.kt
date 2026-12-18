package org.ichderbuchhalter.auth

import io.quarkus.test.common.QuarkusTestResource
import io.quarkus.test.junit.QuarkusTest
import org.ichderbuchhalter.storage.SqliteTestResource
import io.quarkus.test.junit.TestProfile
import io.restassured.RestAssured.given
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

@QuarkusTest
@QuarkusTestResource(SqliteTestResource::class, restrictToAnnotatedClass = true)
@TestProfile(AuthenticationProfile::class)
class AuthenticationPagesTest {
    @ParameterizedTest
    @ValueSource(strings = ["uk", "de", "en"])
    fun anonymousVisitorCanOpenARegistrationFormInEachInterfaceLanguage(language: String) {
        val response = given().queryParam("language", language).get("/auth/register")
        response.then().statusCode(200).contentType("text/html")
        val html = response.body.asString()
        assertThat(html).containsPattern("<html[^>]*lang=[\"']$language[\"']")
        assertThat(html).containsPattern("<input[^>]*name=[\"']email[\"']")
        assertThat(html).containsPattern("<input[^>]*name=[\"']password[\"']")
        assertThat(html).containsPattern("<input[^>]*type=[\"']password[\"']")
        assertThat(response.cookies).doesNotContainKey("quarkus-credential")
    }

    @ParameterizedTest
    @ValueSource(strings = ["uk", "de", "en"])
    fun anonymousVisitorCanOpenTheFrameworkLoginFormInEachInterfaceLanguage(language: String) {
        val response = given().queryParam("language", language).get("/auth/login")
        response.then().statusCode(200).contentType("text/html")
        val html = response.body.asString()
        assertThat(html).containsPattern("<html[^>]*lang=[\"']$language[\"']")
        assertThat(html).containsPattern("<form[^>]*action=[\"']/j_security_check[\"']")
        assertThat(html).containsPattern("<input[^>]*name=[\"']j_username[\"']")
        assertThat(html).containsPattern("<input[^>]*name=[\"']j_password[\"']")
    }
}
