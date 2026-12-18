package org.ichderbuchhalter.auth.recovery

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
@TestProfile(PasswordRecoveryProfile::class)
class PasswordRecoveryPrivacyTest : PasswordRecoverySupport() {
    @Test
    fun confirmedPendingAndUnknownAddressesHaveTheSamePublicResponse() {
        confirmedAccount()
        val pending = AuthenticationRequests(mailbox)
        pending.register().then().statusCode(202)
        val verification = pending.token()
        mailbox.clear()
        val responses = listOf(account.email, pending.email, "unknown-${account.email}").map { recover(it) }
        responses.forEach(::accepted)
        assertThat(responses.map { it.body() }.distinct()).hasSize(1)
        assertThat(mailbox.getMailsSentTo(account.email)).hasSize(1)
        assertThat(mailbox.getMailsSentTo(pending.email)).isEmpty()
        pending.login().then().statusCode(401)
        pending.verify(verification).then().statusCode(200)
        pending.login().then().statusCode(200)
        account.login(address = "unknown-${account.email}").then().statusCode(401)
    }

    @Test
    fun emailCaseAndWhitespaceReferToTheSameConfirmedAccount() {
        confirmedAccount()
        accepted(recover("  ${account.email.uppercase()}  "))
        assertThat(mailbox.getMailsSentTo(account.email)).hasSize(1)
        reset(resetToken()).then().statusCode(200)
        account.login(secret = newPassword).then().statusCode(200)
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "not-an-email", "missing@", "@example.test", "a\r\nb@example.test"])
    fun malformedAddressIsRejectedWithoutSendingMail(email: String) {
        assertThat(recover(email).statusCode()).isEqualTo(400)
        assertThat(mailbox.totalMessagesSent).isZero()
    }

    @Test
    fun forwardedHostCannotChangeTheResetLinkDestination() {
        confirmedAccount()
        accepted(recover(forwardedHost = "attacker.example"))
        val link = resetLink()
        assertThat(link.host).isEqualTo("localhost")
        assertThat(link.port).isEqualTo(8081)
    }

    @Test
    fun crossOriginRecoveryRequestDoesNotSendMailOrChangeCredentials() {
        confirmedAccount()
        assertThat(recover(origin = "https://unrelated.example").statusCode()).isEqualTo(403)
        assertThat(mailbox.totalMessagesSent).isZero()
        account.login().then().statusCode(200)
    }

    @Test
    fun resetTokenCannotBeUsedAsAnEmailConfirmation() {
        confirmedAccount()
        val token = issueReset()
        account.verify(token).then().statusCode(400)
        reset(token).then().statusCode(200)
    }

    @Test
    fun confirmationTokenCannotResetOrActivateAPendingAccount() {
        account.register().then().statusCode(202)
        val token = account.token()
        reset(token).then().statusCode(400)
        account.login(secret = newPassword).then().statusCode(401)
        account.verify(token).then().statusCode(200)
        account.login().then().statusCode(200)
    }

    @Test
    fun resettingOneAccountDoesNotChangeAnotherAccountsPasswordOrSessions() {
        confirmedAccount()
        val other = AuthenticationRequests(mailbox)
        val cookies = other.session()
        mailbox.clear()
        val token = issueReset()
        reset(token).then().statusCode(200)
        other.login().then().statusCode(200)
        other.request().cookies(cookies).get("/auth/me").then().statusCode(200)
        assertThat(mailbox.getMailsSentTo(other.email)).isEmpty()
    }
}
