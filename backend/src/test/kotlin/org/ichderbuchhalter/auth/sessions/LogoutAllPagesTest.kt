package org.ichderbuchhalter.auth.sessions

import io.quarkus.test.common.QuarkusTestResource
import io.quarkus.test.junit.QuarkusTest
import io.quarkus.test.junit.TestProfile
import org.assertj.core.api.Assertions.assertThat
import org.ichderbuchhalter.storage.SqliteTestResource
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

@QuarkusTest
@QuarkusTestResource(SqliteTestResource::class, restrictToAnnotatedClass = true)
@TestProfile(ServerSessionProfile::class)
class LogoutAllPagesTest : ServerSessionSupport() {
    @ParameterizedTest
    @CsvSource(
        "uk, Вийти з усіх пристроїв",
        "de, Auf allen Geräten abmelden",
        "en, Sign out on all devices",
    )
    fun theAccountPageOffersALocalizedFormThatSignsOutAllDevices(language: String, label: String) {
        val current = signedInBrowser().snapshot()
        val sibling = signedInBrowser().snapshot()
        val response = account.request().cookies(current).queryParam("language", language).get("/auth/account")
        response.then().statusCode(200).contentType("text/html")
        val html = response.body.asString()
        val form = Regex("<form\\b[^>]*>.*?</form>", RegexOption.DOT_MATCHES_ALL).findAll(html)
            .map { it.value }.singleOrNull { it.contains(Regex("action=[\"']/auth/logout-all[\"']")) }

        assertThat(form).describedAs("Account page must offer the logout-all form in %s", language).isNotNull()
        assertThat(form!!).containsPattern("method=[\"']post[\"']")
            .contains("data-logout").containsPattern("data-language=[\"']$language[\"']")
            .containsPattern("<button\\b[^>]*>\\s*${Regex.escape(label)}\\s*</button>")

        account.request().cookies(current).post("/auth/logout-all").then().statusCode(204)
        assertRevoked(current)
        assertRevoked(sibling)
    }
}
