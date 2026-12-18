package org.ichderbuchhalter.auth.resend

import io.quarkus.test.common.QuarkusTestResource
import io.quarkus.test.junit.QuarkusTest
import io.quarkus.test.junit.TestProfile
import org.assertj.core.api.Assertions.assertThat
import org.ichderbuchhalter.storage.SqliteTestResource
import org.junit.jupiter.api.Test
import java.util.concurrent.Callable
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

@QuarkusTest
@QuarkusTestResource(SqliteTestResource::class, restrictToAnnotatedClass = true)
@TestProfile(ResendProfile::class)
class ResendConfirmationConcurrencyTest : ResendTestSupport() {
    @Test
    fun simultaneousResendsSendOnlyOneReplacementWithAUsableToken() {
        val original = pendingAccount()
        afterCooldown()
        assertThat(together(List(2) { { browser.resend(account.email).statusCode() } })).containsOnly(202)
        assertThat(mailbox.getMailsSentTo(account.email)).hasSize(2)
        account.verify(original).then().statusCode(400)
        account.verify(latestToken()).then().statusCode(200)
    }

    @Test
    fun racingResendAndConfirmationCannotReactivateOrLeaveAnUnusableAccount() {
        val original = pendingAccount()
        afterCooldown()
        val statuses = together(listOf(
            { account.verify(original).statusCode },
            { browser.resend(account.email).statusCode() },
        ))
        assertThat(statuses[1]).isEqualTo(202)
        assertThat(statuses[0]).isIn(200, 400)
        if (statuses[0] == 200) {
            assertThat(mailbox.getMailsSentTo(account.email)).hasSize(1)
        } else {
            assertThat(mailbox.getMailsSentTo(account.email)).hasSize(2)
            account.verify(latestToken()).then().statusCode(200)
        }
        account.login().then().statusCode(200)
    }

    @Test
    fun concurrentRequestsCannotOverrunTheIpQuota() {
        repeat(19) { accepted(browser.resend("$it-${account.email}")) }
        val statuses = together(List(2) { index -> { browser.resend("last-$index-${account.email}").statusCode() } })
        assertThat(statuses).containsExactlyInAnyOrder(202, 429)
        assertThat(mailbox.totalMessagesSent).isZero()
    }

    @Test
    fun concurrentRequestsFromDifferentIpsCannotOverrunTheEmailQuota() {
        repeat(4) { accepted(browser.resend(account.email)) }
        ResendRequests().use { anotherIp ->
            val statuses = together(listOf(
                { browser.resend(account.email).statusCode() },
                { anotherIp.resend(account.email).statusCode() },
            ))
            assertThat(statuses).containsExactlyInAnyOrder(202, 429)
        }
        assertThat(mailbox.totalMessagesSent).isZero()
    }

    private fun together(actions: List<() -> Int>): List<Int> {
        val barrier = CyclicBarrier(actions.size)
        return Executors.newFixedThreadPool(actions.size).use { executor ->
            actions.map { action -> executor.submit(Callable {
                barrier.await(10, TimeUnit.SECONDS)
                action()
            }) }.map { it.get(30, TimeUnit.SECONDS) }
        }
    }
}
