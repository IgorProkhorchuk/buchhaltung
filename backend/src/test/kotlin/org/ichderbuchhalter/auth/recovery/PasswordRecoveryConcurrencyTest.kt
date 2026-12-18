package org.ichderbuchhalter.auth.recovery

import io.quarkus.test.common.QuarkusTestResource
import io.quarkus.test.junit.QuarkusTest
import io.quarkus.test.junit.TestProfile
import org.assertj.core.api.Assertions.assertThat
import org.ichderbuchhalter.auth.AuthenticationBrowser
import org.ichderbuchhalter.storage.SqliteTestResource
import org.junit.jupiter.api.Test
import java.util.concurrent.Callable
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

@QuarkusTest
@QuarkusTestResource(SqliteTestResource::class, restrictToAnnotatedClass = true)
@TestProfile(PasswordRecoveryProfile::class)
class PasswordRecoveryConcurrencyTest : PasswordRecoverySupport() {
    @Test
    fun concurrentUseOfOneTokenChangesThePasswordExactlyOnce() {
        confirmedAccount()
        val cookies = credential()
        val token = issueReset()
        val passwords = listOf(newPassword, "Another concurrent learning password!")
        val statuses = together(passwords.map { password -> { reset(token, password).statusCode } })
        assertThat(statuses).containsExactlyInAnyOrder(200, 400)
        val winner = passwords[statuses.indexOf(200)]
        val loser = passwords[statuses.indexOf(400)]
        account.login(secret = winner).then().statusCode(200)
        account.login(secret = loser).then().statusCode(401)
        account.login().then().statusCode(401)
        identity(cookies).then().statusCode(401)
    }

    @Test
    fun concurrentRecoveryRequestsDeliverOnlyOneUsableToken() {
        confirmedAccount()
        val statuses = together(List(2) { { recover().statusCode() } })
        assertThat(statuses).containsOnly(202)
        assertThat(mailbox.getMailsSentTo(account.email)).hasSize(1)
        reset(resetToken()).then().statusCode(200)
    }

    @Test
    fun concurrentRequestsCannotOverrunTheIpQuota() {
        repeat(19) { accepted(recover("$it-${account.email}")) }
        val statuses = together(List(2) { index -> { recover("last-$index-${account.email}").statusCode() } })
        assertThat(statuses).containsExactlyInAnyOrder(202, 429)
        assertThat(mailbox.totalMessagesSent).isZero()
    }

    @Test
    fun concurrentRequestsFromDifferentIpsCannotOverrunTheEmailQuota() {
        repeat(4) { accepted(recover()) }
        AuthenticationBrowser().use { otherIp ->
            val statuses = together(listOf({ recover().statusCode() }, { recover(client = otherIp).statusCode() }))
            assertThat(statuses).containsExactlyInAnyOrder(202, 429)
        }
    }

    @Test
    fun racingOldPasswordLoginCannotLeaveAUsableSessionAfterReset() {
        confirmedAccount()
        val token = issueReset()
        val responses = together(listOf({ account.login() }, { reset(token) }))
        assertThat(responses[1].statusCode).isEqualTo(200)
        assertThat(responses[0].statusCode).isIn(200, 401)
        if (responses[0].statusCode == 200) {
            assertThat(responses[0].cookies).containsKey("quarkus-credential")
            identity(responses[0].cookies).then().statusCode(401)
        }
        account.login().then().statusCode(401)
        val fresh = account.login(secret = newPassword)
        fresh.then().statusCode(200)
        identity(fresh.cookies).then().statusCode(200)
    }

    private fun <T> together(actions: List<() -> T>): List<T> {
        val barrier = CyclicBarrier(actions.size)
        return Executors.newFixedThreadPool(actions.size).use { executor ->
            actions.map { action -> executor.submit(Callable {
                barrier.await(10, TimeUnit.SECONDS)
                action()
            }) }.map { it.get(30, TimeUnit.SECONDS) }
        }
    }
}
