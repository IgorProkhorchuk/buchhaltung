package org.ichderbuchhalter.auth.resend

import io.quarkus.test.common.QuarkusTestResource
import io.quarkus.test.junit.QuarkusTest
import io.quarkus.test.junit.TestProfile
import org.assertj.core.api.Assertions.assertThat
import org.ichderbuchhalter.auth.AuthenticationRequests
import org.ichderbuchhalter.storage.SqliteTestResource
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

@QuarkusTest
@QuarkusTestResource(SqliteTestResource::class, restrictToAnnotatedClass = true)
@TestProfile(ResendProfile::class)
class ResendConfirmationPrivacyTest : ResendTestSupport() {
    @Test
    fun pendingConfirmedAndUnknownAddressesHaveTheSamePublicResponse() {
        pendingAccount()
        val confirmed = AuthenticationRequests(mailbox)
        confirmed.activate()
        val unknown = AuthenticationRequests(mailbox)
        afterCooldown()
        mailbox.clear()
        val responses = listOf(account.email, confirmed.email, unknown.email).map { browser.resend(it) }
        responses.forEach(::accepted)
        assertThat(responses.map { it.body() }.distinct()).hasSize(1)
        assertThat(mailbox.getMailsSentTo(account.email)).hasSize(1)
        assertThat(mailbox.getMailsSentTo(confirmed.email)).isEmpty()
        assertThat(mailbox.getMailsSentTo(unknown.email)).isEmpty()
        confirmed.login().then().statusCode(200)
        unknown.login().then().statusCode(401)
    }

    @Test
    fun emailCaseAndWhitespaceReferToTheSamePendingAccount() {
        pendingAccount()
        afterCooldown()
        accepted(browser.resend("  ${account.email.uppercase()}  "))
        assertThat(mailbox.getMailsSentTo(account.email)).hasSize(2)
        account.verify(latestToken()).then().statusCode(200)
        account.login().then().statusCode(200)
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "not-an-email", "missing@", "@example.test", "a\r\nb@example.test"])
    fun malformedAddressIsRejectedWithoutSendingMail(email: String) {
        assertThat(browser.resend(email).statusCode()).isEqualTo(400)
        assertThat(mailbox.totalMessagesSent).isZero()
    }

    @Test
    fun crossOriginRequestDoesNotSendMailOrInvalidateTheExistingToken() {
        val original = pendingAccount()
        afterCooldown()
        assertThat(browser.resend(account.email, origin = "https://unrelated.example").statusCode()).isEqualTo(403)
        assertThat(mailbox.getMailsSentTo(account.email)).hasSize(1)
        account.verify(original).then().statusCode(200)
    }

    @Test
    fun forwardedHostCannotChangeTheDestinationOfAResentLink() {
        pendingAccount()
        afterCooldown()
        accepted(browser.resend(account.email, forwardedHost = "attacker.example"))
        val link = account.verificationLink(mailbox.getMailsSentTo(account.email).last())
        assertThat(link.host).isEqualTo("localhost")
        assertThat(link.port).isEqualTo(8081)
    }

    @Test
    fun openingAResendUrlWithAnEmailParameterDoesNotSendOrReplaceConfirmation() {
        val original = pendingAccount()
        afterCooldown()
        account.request().queryParam("email", account.email).get("/auth/resend-verification")
            .then().statusCode(200)
        assertThat(mailbox.getMailsSentTo(account.email)).hasSize(1)
        account.verify(original).then().statusCode(200)
    }
}
