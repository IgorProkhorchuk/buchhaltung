package org.ichderbuchhalter.auth.resend

import io.quarkus.test.common.QuarkusTestResource
import io.quarkus.test.junit.QuarkusTest
import io.quarkus.test.junit.TestProfile
import org.assertj.core.api.Assertions.assertThat
import org.ichderbuchhalter.storage.SqliteTestResource
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

@QuarkusTest
@QuarkusTestResource(SqliteTestResource::class, restrictToAnnotatedClass = true)
@TestProfile(ResendProfile::class)
class ResendConfirmationPagesTest : ResendTestSupport() {
    @ParameterizedTest
    @ValueSource(strings = ["uk", "de", "en"])
    fun anonymousVisitorCanOpenAResendFormWithoutTriggeringDelivery(language: String) {
        val response = account.request().queryParam("language", language).get("/auth/resend-verification")
        response.then().statusCode(200).contentType("text/html")
        val html = response.body.asString()
        assertThat(html).containsPattern("<html[^>]*lang=[\"']$language[\"']")
        assertThat(html).containsPattern("<form[^>]*action=[\"']/auth/resend-verification[\"']")
        assertThat(html).containsPattern("<input[^>]*name=[\"']email[\"']")
        assertThat(mailbox.totalMessagesSent).isZero()
    }

    @ParameterizedTest
    @ValueSource(strings = ["uk", "de", "en"])
    fun loginPageOffersTheResendFormInTheCurrentLanguage(language: String) {
        val response = account.request().queryParam("language", language).get("/auth/login")
        response.then().statusCode(200)
        assertThat(response.body.asString()).contains("/auth/resend-verification?language=$language")
    }

    @ParameterizedTest
    @ValueSource(strings = ["uk", "de", "en"])
    fun resentEmailAndResponseUseTheRequestedLanguageWithoutChangingTheAccount(language: String) {
        pendingAccount()
        afterCooldown()
        val response = browser.resend(account.email, language = language)
        accepted(response)
        assertThat(response.body()).containsPattern("<html[^>]*lang=[\"']$language[\"']")
        val mail = mailbox.getMailsSentTo(account.email).last()
        val expectedSubject = when (language) {
            "de" -> "E-Mail bestätigen"
            "en" -> "Confirm your email"
            else -> "Підтвердження email"
        }
        assertThat(mail.subject).isEqualTo(expectedSubject)
        assertThat(mail.text).contains("language=$language").doesNotContain(account.password)
        account.verify(latestToken()).then().statusCode(200)
        account.login().then().statusCode(200)
    }
}
