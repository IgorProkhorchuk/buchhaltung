package org.ichderbuchhalter.auth.limits

import io.quarkus.test.common.QuarkusTestResource
import io.quarkus.test.junit.QuarkusTest
import io.quarkus.test.junit.TestProfile
import org.assertj.core.api.Assertions.assertThat
import org.ichderbuchhalter.auth.localization.AuthCopy
import org.ichderbuchhalter.storage.SqliteTestResource
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

@QuarkusTest
@QuarkusTestResource(SqliteTestResource::class, restrictToAnnotatedClass = true)
@TestProfile(AuthenticationLimitsProfile::class)
class AuthenticationLimitPagesTest : AuthenticationLimitsSupport() {
    @ParameterizedTest
    @ValueSource(strings = ["uk", "de", "en"])
    fun theLoginFormCarriesItsLanguageIntoTheSubmission(language: String) {
        val response = account.request().queryParam("language", language).get("/auth/login")
        response.then().statusCode(200).contentType("text/html")
        assertThat(response.body().asString()).containsPattern(
            "<input(?=[^>]*name=[\"']language[\"'])(?=[^>]*value=[\"']$language[\"'])[^>]*>")
    }

    @ParameterizedTest
    @ValueSource(strings = ["uk", "de", "en"])
    fun limitedRegistrationDisplaysALocalizedMessageWithoutEchoingCredentials(language: String) {
        repeat(3) { assertThat(register().statusCode()).isEqualTo(202) }
        val response = register(language = language)
        limited(response, 60)
        assertThat(response.headers().firstValue("Content-Type").orElse("")).contains("text/html")
        assertThat(response.body()).containsPattern("<html[^>]*lang=[\"']$language[\"']")
            .contains(AuthCopy.forLanguage(language).tooManyRequests)
    }

    @ParameterizedTest
    @ValueSource(strings = ["uk", "de", "en"])
    fun limitedLoginReturnsALocalizedMessageForTheSignInForm(language: String) {
        repeat(4) { assertThat(login().statusCode()).isEqualTo(401) }
        val response = login(language = language)
        limited(response, 120)
        assertThat(response.headers().firstValue("Content-Type").orElse("")).contains("text/html")
        assertThat(response.body()).containsPattern("<html[^>]*lang=[\"']$language[\"']")
            .contains(AuthCopy.forLanguage(language).tooManyRequests)
    }
}
