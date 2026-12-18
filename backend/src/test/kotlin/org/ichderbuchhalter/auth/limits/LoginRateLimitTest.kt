package org.ichderbuchhalter.auth.limits

import io.quarkus.test.common.QuarkusTestResource
import io.quarkus.test.junit.QuarkusTest
import io.quarkus.test.junit.TestProfile
import jakarta.inject.Inject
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
class LoginRateLimitTest : AuthenticationLimitsSupport() {
    @Inject lateinit var passwords: ObservedPasswordRequests

    @Test
    fun theFifthLoginAttemptForAnEmailIsLimitedAcrossSourceIps() {
        repeat(4) { assertThat(login().statusCode()).isEqualTo(401) }
        AuthenticationBrowser().use { limited(login(client = it), 120) }
    }

    @Test
    fun caseAndWhitespaceCannotBypassTheLoginEmailQuota() {
        repeat(4) { assertThat(login().statusCode()).isEqualTo(401) }
        limited(login("  ${account.email.uppercase()}  "), 120)
    }

    @ParameterizedTest
    @ValueSource(strings = ["confirmed", "pending", "unknown"])
    fun loginBudgetsDoNotDiscloseWhetherAnAccountExistsOrIsConfirmed(state: String) {
        prepareAccount(state)
        repeat(4) { assertThat(login().statusCode()).isEqualTo(401) }
        limited(login(), 120)
    }

    @Test
    fun successfulLoginsConsumeSlotsWithoutRevokingTheirExistingSessions() {
        prepareAccount()
        val sessions = List(4) { credential(login(password = account.password)) }
        limited(login(password = account.password, cookies = sessions.first()), 120)
        sessions.forEach(::assertSignedIn)
        account.request().cookies(sessions.first()).post("/auth/logout").then().statusCode(204)
        assertSignedIn(sessions.last())
    }

    @Test
    fun aSuccessfulLoginDoesNotResetTheEarlierFailedAttemptBudget() {
        prepareAccount()
        repeat(3) { assertThat(login().statusCode()).isEqualTo(401) }
        val cookies = credential(login(password = account.password))
        limited(login(password = account.password), 120)
        assertSignedIn(cookies)
    }

    @Test
    fun aLimitedLoginDoesNotReachThePasswordVerificationProvider() {
        prepareAccount()
        repeat(4) { assertThat(login().statusCode()).isEqualTo(401) }
        assertThat(passwords.count(account.email)).isEqualTo(4)
        limited(login(password = account.password), 120)
        assertThat(passwords.count(account.email)).isEqualTo(4)
    }

    @Test
    fun theEighthLoginFromAnIpIsLimitedAcrossDifferentEmails() {
        repeat(7) { assertThat(login("$it-${account.email}").statusCode()).isEqualTo(401) }
        limited(login("next-${account.email}"), 120)
        AuthenticationBrowser().use { assertThat(login("next-${account.email}", client = it).statusCode()).isEqualTo(401) }
    }

    @Test
    fun aRollingLoginWindowReleasesOnlyExpiredSlotsAndRoundsRetryAfterUp() {
        repeat(4) {
            assertThat(login().statusCode()).isEqualTo(401)
            if (it < 3) advanceSeconds(30)
        }
        clock.advance(Duration.ofMillis(29500))
        limited(login(), 1)
        clock.advance(Duration.ofMillis(500))
        assertThat(login().statusCode()).isEqualTo(401)
        limited(login(), 30)
    }

    @Test
    fun blockedLoginRequestsDoNotExtendTheIpWindow() {
        repeat(7) { assertThat(login("$it-${account.email}").statusCode()).isEqualTo(401) }
        advanceSeconds(119)
        limited(login("blocked-${account.email}"), 1)
        advanceSeconds(1)
        assertThat(login("released-${account.email}").statusCode()).isEqualTo(401)
    }

    @Test
    fun forwardedHeadersCannotBypassTheLoginIpQuota() {
        repeat(7) {
            assertThat(login("$it-${account.email}", forwardedFor = "192.0.2.${it + 1}").statusCode()).isEqualTo(401)
        }
        limited(login("next-${account.email}", forwardedFor = "198.51.100.1"), 120)
    }

    @Test
    fun attemptsWithAMissingPasswordStillConsumeTheLoginEmailBudget() {
        repeat(4) {
            assertThat(browser.post("/j_security_check", mapOf("j_username" to account.email)).statusCode()).isEqualTo(401)
        }
        limited(login(), 120)
    }

    @Test
    fun retryAfterWaitsUntilBothTheEmailAndIpBudgetsHaveAFreeSlot() {
        repeat(7) { assertThat(login("$it-${account.email}").statusCode()).isEqualTo(401) }
        advanceSeconds(30)
        AuthenticationBrowser().use { other ->
            repeat(4) { assertThat(login(client = other).statusCode()).isEqualTo(401) }
        }
        advanceSeconds(15)
        limited(login(), 105)
        advanceSeconds(75)
        limited(login(), 30)
        advanceSeconds(30)
        assertThat(login().statusCode()).isEqualTo(401)
    }

    @Test
    fun emailLimitedRequestsDoNotConsumeAnotherIpsRemainingSlots() {
        AuthenticationBrowser().use { other ->
            repeat(4) { assertThat(login(client = other).statusCode()).isEqualTo(401) }
        }
        repeat(4) { limited(login(), 120) }
        repeat(7) { assertThat(login("$it-${account.email}").statusCode()).isEqualTo(401) }
        limited(login("next-${account.email}"), 120)
    }
}
