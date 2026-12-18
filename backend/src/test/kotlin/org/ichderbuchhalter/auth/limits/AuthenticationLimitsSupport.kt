package org.ichderbuchhalter.auth.limits

import io.quarkus.mailer.MockMailbox
import jakarta.inject.Inject
import org.assertj.core.api.Assertions.assertThat
import org.ichderbuchhalter.auth.AuthenticationBrowser
import org.ichderbuchhalter.auth.AuthenticationRequests
import org.ichderbuchhalter.auth.AuthenticationTestClock
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import java.net.http.HttpResponse
import java.time.Duration
import java.util.concurrent.Callable
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

abstract class AuthenticationLimitsSupport {
    @Inject lateinit var mailbox: MockMailbox
    @Inject lateinit var clock: AuthenticationTestClock
    internal lateinit var account: AuthenticationRequests
    internal lateinit var browser: AuthenticationBrowser
    internal val incorrectPassword = "An incorrect learning password!"

    @BeforeEach
    fun prepareIndependentRequestBudgets() {
        clock.reset()
        mailbox.clear()
        account = AuthenticationRequests(mailbox)
        browser = AuthenticationBrowser()
    }

    @AfterEach
    fun closeBrowser() { browser.close() }

    internal fun register(
        email: String = account.email, client: AuthenticationBrowser = browser, language: String = "uk",
        origin: String = "http://localhost:8081", forwardedFor: String? = null,
    ): HttpResponse<String> = client.post("/auth/register",
        mapOf("email" to email, "password" to account.password, "language" to language), origin, forwardedFor)

    internal fun login(
        email: String = account.email, password: String = incorrectPassword,
        client: AuthenticationBrowser = browser, language: String = "uk",
        origin: String = "http://localhost:8081", forwardedFor: String? = null,
        cookies: Map<String, String> = emptyMap(),
    ): HttpResponse<String> = client.post("/j_security_check",
        mapOf("j_username" to email, "j_password" to password, "language" to language), origin, forwardedFor,
        cookies = cookies)

    internal fun prepareAccount(state: String = "confirmed") {
        if (state == "unknown") return
        AuthenticationBrowser().use { assertThat(register(client = it).statusCode()).isEqualTo(202) }
        if (state == "confirmed") account.verify().then().statusCode(200)
        advanceSeconds(60)
        mailbox.clear()
    }

    internal fun advanceSeconds(seconds: Long) { clock.advance(Duration.ofSeconds(seconds)) }

    internal fun limited(response: HttpResponse<String>, retryAfter: Int) {
        assertThat(response.statusCode()).isEqualTo(429)
        assertThat(response.headers().firstValue("Retry-After").orElse("")).isEqualTo(retryAfter.toString())
        assertThat(response.headers().firstValue("Cache-Control").orElse("")).contains("no-store")
        assertThat(response.headers().allValues("Set-Cookie")).noneMatch { it.startsWith("quarkus-credential=") }
        assertThat(response.body()).doesNotContain(account.email, account.password, incorrectPassword)
    }

    internal fun credential(response: HttpResponse<String>): Map<String, String> {
        assertThat(response.statusCode()).isEqualTo(200)
        val cookie = response.headers().allValues("Set-Cookie").single { it.startsWith("quarkus-credential=") }
        return mapOf("quarkus-credential" to cookie.substringBefore(';').substringAfter('='))
    }

    internal fun assertSignedIn(cookies: Map<String, String>) {
        account.request().cookies(cookies).get("/auth/me").then().statusCode(200)
            .body("email", org.hamcrest.CoreMatchers.`is`(account.email))
    }

    internal fun <T> together(actions: List<() -> T>): List<T> {
        val barrier = CyclicBarrier(actions.size)
        return Executors.newFixedThreadPool(actions.size).use { executor ->
            actions.map { action -> executor.submit(Callable {
                barrier.await(10, TimeUnit.SECONDS)
                action()
            }) }.map { it.get(30, TimeUnit.SECONDS) }
        }
    }
}
