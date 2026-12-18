package org.ichderbuchhalter.auth.recovery

import io.quarkus.test.common.QuarkusTestResource
import io.quarkus.test.junit.QuarkusTest
import io.quarkus.test.junit.TestProfile
import org.assertj.core.api.Assertions.assertThat
import org.ichderbuchhalter.auth.AuthenticationBrowser
import org.ichderbuchhalter.storage.SqliteTestResource
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.net.http.HttpResponse
import java.time.Duration

@QuarkusTest
@QuarkusTestResource(SqliteTestResource::class, restrictToAnnotatedClass = true)
@TestProfile(PasswordRecoveryProfile::class)
class PasswordRecoveryRateLimitTest : PasswordRecoverySupport() {
    @Test
    fun sixthRequestForAnEmailIsLimitedAcrossSourceIps() {
        confirmedAccount()
        repeat(5) {
            accepted(recover())
            if (it < 4) afterCooldown()
        }
        assertThat(mailbox.getMailsSentTo(account.email)).hasSize(5)
        val current = resetToken()
        AuthenticationBrowser().use { limited(recover(client = it), 3360) }
        reset(current).then().statusCode(200)
    }

    @Test
    fun whitespaceAndCaseCannotBypassTheEmailQuota() {
        repeat(5) { accepted(recover()) }
        limited(recover("  ${account.email.uppercase()}  "), 3600)
        assertThat(mailbox.totalMessagesSent).isZero()
    }

    @ParameterizedTest
    @ValueSource(strings = ["confirmed", "pending", "unknown"])
    fun quotaCountsRequestsIndependentlyOfAccountExistenceAndSendingCooldown(state: String) {
        when (state) {
            "confirmed" -> confirmedAccount()
            "pending" -> account.register().then().statusCode(202)
        }
        mailbox.clear()
        repeat(5) { accepted(recover()) }
        limited(recover(), 3600)
        assertThat(mailbox.getMailsSentTo(account.email)).hasSize(if (state == "confirmed") 1 else 0)
    }

    @Test
    fun rollingEmailWindowReleasesOnlyTheExpiredRequest() {
        repeat(5) {
            accepted(recover())
            if (it < 4) afterCooldown()
        }
        clock.advance(Duration.ofSeconds(3359))
        limited(recover(), 1)
        clock.advance(Duration.ofSeconds(1))
        accepted(recover())
        limited(recover(), 60)
    }

    @Test
    fun twentyFirstRequestFromOneIpIsLimitedAcrossDifferentAddresses() {
        repeat(20) { accepted(recover("$it-${account.email}")) }
        limited(recover("next-${account.email}"), 3600)
        AuthenticationBrowser().use { accepted(recover("next-${account.email}", client = it)) }
        assertThat(mailbox.totalMessagesSent).isZero()
    }

    @Test
    fun rejectedIpRequestsDoNotExtendTheRollingWindow() {
        repeat(20) { accepted(recover("$it-${account.email}")) }
        clock.advance(Duration.ofSeconds(3599))
        limited(recover("blocked-${account.email}"), 1)
        clock.advance(Duration.ofSeconds(1))
        accepted(recover("released-${account.email}"))
    }

    @Test
    fun spoofedForwardedAddressesDoNotBypassTheRealIpQuota() {
        repeat(20) { accepted(recover("$it-${account.email}", forwardedFor = "192.0.2.${it + 1}")) }
        limited(recover("next-${account.email}", forwardedFor = "198.51.100.1"), 3600)
    }

    @Test
    fun exceedingTheIpQuotaPreservesTheCurrentTokenAndSessions() {
        confirmedAccount()
        val cookies = credential()
        val token = issueReset()
        afterCooldown()
        repeat(19) { accepted(recover("$it-${account.email}")) }
        limited(recover(), 3540)
        assertThat(mailbox.getMailsSentTo(account.email)).hasSize(1)
        identity(cookies).then().statusCode(200)
        reset(token).then().statusCode(200)
    }

    @Test
    fun confirmationResendsAndPasswordRecoveryHaveIndependentRequestBudgets() {
        repeat(20) { index ->
            val email = if (index < 5) account.email else "$index-${account.email}"
            val response = browser.post("/auth/resend-verification", mapOf("email" to email))
            assertThat(response.statusCode()).isEqualTo(202)
        }
        accepted(recover())
        assertThat(mailbox.totalMessagesSent).isZero()
    }

    private fun limited(response: HttpResponse<String>, retryAfter: Int) {
        assertThat(response.statusCode()).isEqualTo(429)
        assertThat(response.headers().firstValue("Retry-After").orElse("")).isEqualTo(retryAfter.toString())
        assertThat(response.headers().firstValue("Cache-Control").orElse("")).contains("no-store")
        assertThat(response.headers().allValues("Set-Cookie")).noneMatch { it.startsWith("quarkus-credential=") }
        assertThat(response.body()).doesNotContain(account.email, account.password, newPassword)
    }
}
