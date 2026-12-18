package org.ichderbuchhalter.auth.sessions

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
@TestProfile(ServerSessionProfile::class)
class ServerSessionConcurrencyTest : ServerSessionSupport() {
    @Test
    fun requestRacingLogoutCannotLeaveAUsableOriginalOrRenewedCredential() {
        val browser = signedInBrowser()
        val other = signedInBrowser()
        val copy = browser.snapshot()
        advanceSeconds(61)
        val responses = together(listOf(
            { account.request().cookies(copy).get("/auth/me") },
            { account.request().cookies(copy).post("/auth/logout") },
        ))
        assertThat(responses[0].statusCode).isIn(200, 401)
        assertThat(responses[1].statusCode).isEqualTo(204)
        assertRevoked(copy)
        assertRevoked(copy + responses[0].cookies)
        other.identity().then().statusCode(200)
    }

    @Test
    fun simultaneousLogoutsCannotLeaveTheSessionUsable() {
        val browser = signedInBrowser()
        val other = signedInBrowser()
        val copy = browser.snapshot()
        val statuses = together(List(2) { { account.request().cookies(copy).post("/auth/logout").statusCode } })
        assertThat(statuses).contains(204).allMatch { it == 204 || it == 401 }
        assertRevoked(copy)
        other.identity().then().statusCode(200)
    }

    @Test
    fun aNewIndependentLoginSurvivesAConcurrentLogoutOfAnOlderSession() {
        val old = signedInBrowser().snapshot()
        val responses = together(listOf(
            { account.login() },
            { account.request().cookies(old).post("/auth/logout") },
        ))
        assertThat(responses.map { it.statusCode }).containsExactly(200, 204)
        assertThat(responses[0].cookies).containsKey("quarkus-credential")
        assertRevoked(old)
        identity(responses[0].cookies).then().statusCode(200)
    }

    @Test
    fun concurrentRequestsAtTheIdleDeadlineCannotRefreshAnExpiredSession() {
        val copy = signedInBrowser().snapshot()
        advanceSeconds(1800)
        val responses = together(List(2) { { account.request().cookies(copy).get("/auth/me") } })
        assertThat(responses.map { it.statusCode }).containsOnly(401)
        assertRevoked(copy)
        responses.forEach { assertRevoked(copy + it.cookies) }
    }

    @Test
    fun requestRacingPasswordResetCannotRestoreAnOldSession() {
        val browser = signedInBrowser()
        val other = signedInBrowser()
        val copy = browser.snapshot()
        val password = "A different server session password!"
        val responses = together(listOf(
            { identity(copy) },
            { resetPassword(password) },
        ))
        val response = responses[0]
        assertThat(responses[1].statusCode).isEqualTo(200)
        assertThat(response.statusCode).isIn(200, 401)
        assertRevoked(copy)
        assertRevoked(copy + response.cookies)
        assertRevoked(other.snapshot())
        val fresh = account.login(secret = password)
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
