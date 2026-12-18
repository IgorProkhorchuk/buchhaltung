package org.ichderbuchhalter.auth.resend

import io.quarkus.test.common.QuarkusTestResource
import io.quarkus.test.junit.QuarkusTest
import io.quarkus.test.junit.TestProfile
import org.assertj.core.api.Assertions.assertThat
import org.ichderbuchhalter.storage.SqliteTestResource
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.net.http.HttpResponse
import java.time.Duration

@QuarkusTest
@QuarkusTestResource(SqliteTestResource::class, restrictToAnnotatedClass = true)
@TestProfile(ResendProfile::class)
class ResendConfirmationRateLimitTest : ResendTestSupport() {
    @Test
    fun sixthRequestForAnEmailIsLimitedEvenWhenItComesFromAnotherIp() {
        pendingAccount()
        repeat(5) {
            afterCooldown()
            accepted(browser.resend(account.email))
        }
        val current = latestToken()
        ResendRequests().use { anotherIp -> limited(anotherIp.resend(account.email), 3360) }
        assertThat(mailbox.getMailsSentTo(account.email)).hasSize(6)
        account.verify(current).then().statusCode(200)
    }

    @Test
    fun normalizingEmailDoesNotAllowTheAddressQuotaToBeBypassed() {
        repeat(5) { accepted(browser.resend(account.email)) }
        limited(browser.resend("  ${account.email.uppercase()}  "), 3600)
        assertThat(mailbox.totalMessagesSent).isZero()
    }

    @ParameterizedTest
    @ValueSource(strings = ["pending", "confirmed", "unknown"])
    fun addressQuotaCountsRequestsIndependentlyOfAccountExistence(state: String) {
        when (state) {
            "pending" -> pendingAccount()
            "confirmed" -> account.activate()
        }
        val before = mailbox.totalMessagesSent
        repeat(5) { accepted(browser.resend(account.email)) }
        limited(browser.resend(account.email), 3600)
        assertThat(mailbox.totalMessagesSent).isEqualTo(before)
    }

    @Test
    fun rollingAddressWindowReleasesOnlyTheRequestThatHasExpired() {
        repeat(5) {
            accepted(browser.resend(account.email))
            if (it < 4) afterCooldown()
        }
        clock.advance(Duration.ofSeconds(3359))
        limited(browser.resend(account.email), 1)
        clock.advance(Duration.ofSeconds(1))
        accepted(browser.resend(account.email))
        limited(browser.resend(account.email), 60)
    }

    @Test
    fun twentyFirstRequestFromOneIpIsLimitedAcrossDifferentEmailAddresses() {
        repeat(20) { accepted(browser.resend("$it-${account.email}")) }
        limited(browser.resend("next-${account.email}"), 3600)
        assertThat(mailbox.totalMessagesSent).isZero()
        ResendRequests().use { anotherIp -> accepted(anotherIp.resend("other-${account.email}")) }
    }

    @Test
    fun ipQuotaExpiresAfterOneHourWithoutBeingExtendedByRejectedRequests() {
        repeat(20) { accepted(browser.resend("$it-${account.email}")) }
        clock.advance(Duration.ofSeconds(3599))
        limited(browser.resend("blocked-${account.email}"), 1)
        clock.advance(Duration.ofSeconds(1))
        accepted(browser.resend("released-${account.email}"))
    }

    @Test
    fun forgedForwardedAddressesCannotBypassTheActualClientIpQuota() {
        repeat(20) {
            accepted(browser.resend("$it-${account.email}", forwardedFor = "192.0.2.${it + 1}"))
        }
        limited(browser.resend("next-${account.email}", forwardedFor = "198.51.100.1"), 3600)
    }

    @Test
    fun ipLimitPreventsTokenReplacementForAPendingAccount() {
        val original = pendingAccount()
        afterCooldown()
        repeat(20) { accepted(browser.resend("$it-${account.email}")) }
        limited(browser.resend(account.email), 3600)
        assertThat(mailbox.getMailsSentTo(account.email)).hasSize(1)
        account.verify(original).then().statusCode(200)
    }

    private fun limited(response: HttpResponse<String>, retryAfter: Int) {
        assertThat(response.statusCode()).isEqualTo(429)
        assertThat(response.headers().firstValue("Retry-After").orElse("")).isEqualTo(retryAfter.toString())
        assertThat(response.headers().allValues("Set-Cookie")).noneMatch { it.startsWith("quarkus-credential=") }
        assertThat(response.body()).doesNotContain(account.email)
    }
}
