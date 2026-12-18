package org.ichderbuchhalter.auth.limits

import io.quarkus.test.common.QuarkusTestResource
import io.quarkus.test.junit.QuarkusTest
import io.quarkus.test.junit.TestProfile
import org.assertj.core.api.Assertions.assertThat
import org.ichderbuchhalter.auth.AuthenticationBrowser
import org.ichderbuchhalter.storage.SqliteTestResource
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.time.Duration

@QuarkusTest
@QuarkusTestResource(SqliteTestResource::class, restrictToAnnotatedClass = true)
@TestProfile(AuthenticationLimitsProfile::class)
class RegistrationRateLimitTest : AuthenticationLimitsSupport() {
    @Test
    fun theFourthRegistrationForAnEmailIsLimitedEvenFromAnotherIp() {
        repeat(3) { assertThat(register().statusCode()).isEqualTo(202) }
        AuthenticationBrowser().use { limited(register(client = it), 60) }
        assertThat(mailbox.getMailsSentTo(account.email)).hasSize(1)
    }

    @Test
    fun caseAndWhitespaceCannotBypassTheRegistrationEmailQuota() {
        repeat(3) { assertThat(register().statusCode()).isEqualTo(202) }
        limited(register("  ${account.email.uppercase()}  "), 60)
        assertThat(mailbox.getMailsSentTo(account.email)).hasSize(1)
    }

    @ParameterizedTest
    @ValueSource(strings = ["confirmed", "pending", "unknown"])
    fun duplicateAndNewAddressesHaveTheSameRegistrationBudget(state: String) {
        prepareAccount(state)
        repeat(3) { assertThat(register().statusCode()).isEqualTo(202) }
        limited(register(), 60)
        assertThat(mailbox.getMailsSentTo(account.email)).hasSize(if (state == "unknown") 1 else 0)
    }

    @Test
    fun theSixthRegistrationFromAnIpIsLimitedAcrossDifferentEmails() {
        repeat(5) { assertThat(register("$it-${account.email}").statusCode()).isEqualTo(202) }
        val next = "next-${account.email}"
        limited(register(next), 60)
        assertThat(mailbox.getMailsSentTo(next)).isEmpty()
        AuthenticationBrowser().use { assertThat(register(next, it).statusCode()).isEqualTo(202) }
        assertThat(mailbox.getMailsSentTo(next)).hasSize(1)
    }

    @Test
    fun aRollingRegistrationWindowReleasesOnlyExpiredSlotsAndRoundsRetryAfterUp() {
        repeat(3) {
            assertThat(register().statusCode()).isEqualTo(202)
            if (it < 2) advanceSeconds(20)
        }
        clock.advance(Duration.ofMillis(19500))
        limited(register(), 1)
        clock.advance(Duration.ofMillis(500))
        assertThat(register().statusCode()).isEqualTo(202)
        limited(register(), 20)
    }

    @Test
    fun blockedRegistrationRequestsDoNotExtendTheIpWindow() {
        repeat(5) { assertThat(register("$it-${account.email}").statusCode()).isEqualTo(202) }
        advanceSeconds(59)
        limited(register("blocked-${account.email}"), 1)
        advanceSeconds(1)
        assertThat(register("released-${account.email}").statusCode()).isEqualTo(202)
    }

    @Test
    fun forwardedHeadersCannotBypassTheRegistrationIpQuota() {
        repeat(5) {
            assertThat(register("$it-${account.email}", forwardedFor = "192.0.2.${it + 1}").statusCode()).isEqualTo(202)
        }
        limited(register("next-${account.email}", forwardedFor = "198.51.100.1"), 60)
    }

    @Test
    fun aLimitedRegistrationDoesNotCreateAnAccountOrSendMail() {
        repeat(5) { assertThat(register("$it-${account.email}").statusCode()).isEqualTo(202) }
        limited(register(), 60)
        assertThat(mailbox.getMailsSentTo(account.email)).isEmpty()

        advanceSeconds(60)
        assertThat(register().statusCode()).isEqualTo(202)
        assertThat(mailbox.getMailsSentTo(account.email)).hasSize(1)
        account.verify().then().statusCode(200)
        credential(login(password = account.password)).also(::assertSignedIn)
    }

    @Test
    fun limitingADuplicateRegistrationPreservesTheOriginalPasswordAndVerificationLink() {
        assertThat(register().statusCode()).isEqualTo(202)
        val token = account.token()
        repeat(2) { assertThat(register().statusCode()).isEqualTo(202) }
        val replacement = "A different password for a blocked registration!"
        val response = browser.post("/auth/register", mapOf("email" to account.email, "password" to replacement))
        limited(response, 60)
        assertThat(mailbox.getMailsSentTo(account.email)).hasSize(1)
        account.verify(token).then().statusCode(200)
        assertSignedIn(credential(login(password = account.password)))
        assertThat(login(password = replacement).statusCode()).isEqualTo(401)
    }
}
