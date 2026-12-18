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
class LogoutAllConcurrencyTest : ServerSessionSupport() {
    @Test
    fun aConcurrentAuthenticatedRequestCannotRestoreAnyRevokedDeviceSession() {
        val current = signedInBrowser().snapshot()
        val sibling = signedInBrowser().snapshot()
        val third = signedInBrowser().snapshot()
        advanceSeconds(61)

        val responses = together(listOf(
            { identity(sibling) },
            { account.request().cookies(current).post("/auth/logout-all") },
        ))

        assertThat(responses[0].statusCode).isIn(200, 401)
        assertThat(responses[1].statusCode).isEqualTo(204)
        listOf(current, sibling, third, sibling + responses[0].cookies).forEach(::assertRevoked)
        signedInBrowser().identity().then().statusCode(200)
    }

    @Test
    fun simultaneousLogoutAllRequestsCannotLeaveAnyOldSessionUsable() {
        val sessions = List(3) { signedInBrowser().snapshot() }

        val statuses = together(sessions.take(2).map { cookies ->
            { account.request().cookies(cookies).post("/auth/logout-all").statusCode }
        })

        assertThat(statuses).contains(204).allMatch { it == 204 || it == 401 }
        sessions.forEach(::assertRevoked)
        signedInBrowser().identity().then().statusCode(200)
    }

    @Test
    fun aConcurrentSingleDeviceLogoutCannotPreventSigningOutAllOtherDevices() {
        val current = signedInBrowser().snapshot()
        val sibling = signedInBrowser().snapshot()
        val third = signedInBrowser().snapshot()

        val statuses = together(listOf(
            { account.request().cookies(current).post("/auth/logout-all").statusCode },
            { account.request().cookies(sibling).post("/auth/logout").statusCode },
        ))

        assertThat(statuses[0]).isEqualTo(204)
        assertThat(statuses[1]).isIn(204, 401)
        listOf(current, sibling, third).forEach(::assertRevoked)
    }

    @Test
    fun signingOutEverywhereWhileResettingThePasswordCannotRestoreOldAccessOrTheOldPassword() {
        val current = signedInBrowser().snapshot()
        val sibling = signedInBrowser().snapshot()
        val password = "A different password during global sign-out!"

        val responses = together(listOf(
            { account.request().cookies(current).post("/auth/logout-all") },
            { resetPassword(password) },
        ))

        assertThat(responses[0].statusCode).isIn(204, 401)
        assertThat(responses[1].statusCode).isEqualTo(200)
        assertRevoked(current)
        assertRevoked(sibling)
        account.login().then().statusCode(401)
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
