package org.ichderbuchhalter.auth.recovery

import io.quarkus.test.common.QuarkusTestResource
import io.quarkus.test.junit.QuarkusTest
import io.quarkus.test.junit.TestProfile
import org.assertj.core.api.Assertions.assertThat
import org.ichderbuchhalter.storage.SqliteTestResource
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

@QuarkusTest
@QuarkusTestResource(SqliteTestResource::class, restrictToAnnotatedClass = true)
@TestProfile(PasswordRecoveryProfile::class)
class PasswordRecoveryPagesTest : PasswordRecoverySupport() {
    @ParameterizedTest
    @ValueSource(strings = ["uk", "de", "en"])
    fun anonymousVisitorCanOpenARecoveryFormWithoutSendingMail(language: String) {
        val response = account.request().queryParam("language", language).queryParam("email", account.email)
            .get("/auth/forgot-password")
        response.then().statusCode(200).contentType("text/html")
            .header("Cache-Control", org.hamcrest.Matchers.containsString("no-store"))
        val html = response.body.asString()
        assertThat(html).containsPattern("<html[^>]*lang=[\"']$language[\"']")
        assertThat(html).containsPattern("<form[^>]*action=[\"']/auth/forgot-password[\"']")
        assertThat(html).containsPattern("<input[^>]*name=[\"']email[\"']")
        assertThat(mailbox.totalMessagesSent).isZero()
    }

    @ParameterizedTest
    @ValueSource(strings = ["uk", "de", "en"])
    fun loginPageOffersRecoveryInTheCurrentLanguage(language: String) {
        val response = account.request().queryParam("language", language).get("/auth/login")
        response.then().statusCode(200)
        assertThat(response.body.asString()).contains("/auth/forgot-password?language=$language")
    }

    @ParameterizedTest
    @ValueSource(strings = ["uk", "de", "en"])
    fun recoveryEmailAndResponseUseTheRequestedLanguage(language: String) {
        confirmedAccount()
        val response = recover(language = language)
        accepted(response)
        assertThat(response.body()).containsPattern("<html[^>]*lang=[\"']$language[\"']")
        val mail = mailbox.getMailsSentTo(account.email).single()
        assertThat(resetLink(mail).rawQuery).contains("language=$language")
        assertThat(mail.subject).isNotEqualTo(org.ichderbuchhalter.auth.localization.AuthCopy.forLanguage(language).verifyTitle)
        account.login().then().statusCode(200)
    }

    @ParameterizedTest
    @ValueSource(strings = ["uk", "de", "en"])
    fun openingTheEmailedLinkDisplaysAFormWithoutChangingCredentialsOrConsumingTheToken(language: String) {
        confirmedAccount()
        val cookies = credential()
        accepted(recover(language = language))
        val link = resetLink()
        val token = account.token(link)
        val response = account.request().get(link)
        response.then().statusCode(200).contentType("text/html")
            .header("Cache-Control", org.hamcrest.Matchers.containsString("no-store"))
        val html = response.body.asString()
        assertThat(html).containsPattern("<html[^>]*lang=[\"']$language[\"']")
        assertThat(html).containsPattern("<form[^>]*action=[\"']/auth/reset-password[\"']")
        assertThat(html).containsPattern("<input[^>]*name=[\"']token[\"']")
        assertThat(html).containsPattern("<input[^>]*type=[\"']password[\"']")
        assertThat(response.header("Referrer-Policy")).isIn("strict-origin", "no-referrer", "same-origin")
        identity(cookies).then().statusCode(200)
        account.login().then().statusCode(200)
        reset(token).then().statusCode(200)
    }

    @Test
    fun getRequestCannotChangeThePasswordEvenWithTokenAndPasswordParameters() {
        confirmedAccount()
        val token = issueReset()
        account.request().queryParam("token", token).queryParam("password", newPassword)
            .get("/auth/reset-password").then().statusCode(200)
        account.login().then().statusCode(200)
        account.login(secret = newPassword).then().statusCode(401)
        reset(token).then().statusCode(200)
    }
}
