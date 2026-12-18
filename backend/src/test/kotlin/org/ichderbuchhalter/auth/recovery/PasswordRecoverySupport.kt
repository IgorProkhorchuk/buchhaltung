package org.ichderbuchhalter.auth.recovery

import io.quarkus.mailer.Mail
import io.quarkus.mailer.MockMailbox
import io.restassured.response.Response
import jakarta.inject.Inject
import org.assertj.core.api.Assertions.assertThat
import org.ichderbuchhalter.auth.AuthenticationBrowser
import org.ichderbuchhalter.auth.AuthenticationRequests
import org.ichderbuchhalter.auth.AuthenticationTestClock
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import java.net.URI
import java.net.http.HttpResponse
import java.time.Duration

abstract class PasswordRecoverySupport {
    @Inject
    lateinit var mailbox: MockMailbox
    @Inject
    lateinit var clock: AuthenticationTestClock
    internal lateinit var account: AuthenticationRequests
    internal lateinit var browser: AuthenticationBrowser
    internal val newPassword = "A different learning password 2026!"

    @BeforeEach
    fun prepareIndependentRecovery() {
        clock.reset()
        mailbox.clear()
        account = AuthenticationRequests(mailbox)
        browser = AuthenticationBrowser()
    }

    @AfterEach
    fun closeBrowser() { browser.close() }

    internal fun confirmedAccount() {
        account.activate()
        mailbox.clear()
    }

    internal fun recover(
        email: String = account.email, client: AuthenticationBrowser = browser, language: String = "uk",
        origin: String = "http://localhost:8081", forwardedFor: String? = null, forwardedHost: String? = null,
    ): HttpResponse<String> = client.post(
        "/auth/forgot-password", mapOf("email" to email, "language" to language), origin, forwardedFor, forwardedHost,
    )

    internal fun reset(token: String, password: String = newPassword, origin: String = "http://localhost:8081"): Response =
        account.request(origin).formParam("token", token).formParam("password", password)
            .post("/auth/reset-password")

    internal fun resetLink(mail: Mail = mailbox.getMailsSentTo(account.email).last()): URI {
        assertThat(mail.to).containsExactly(account.email)
        assertThat(mail.subject).isNotBlank()
        assertThat(mail.text).doesNotContain(account.password, newPassword)
        val links = Regex("https?://[^\\s<>\"']+").findAll(mail.text).map { URI(it.value) }.toList()
        return links.single { it.path == "/auth/reset-password" }
    }

    internal fun resetToken(): String = account.token(resetLink())

    internal fun issueReset(): String {
        accepted(recover())
        assertThat(mailbox.getMailsSentTo(account.email)).hasSize(1)
        return resetToken()
    }

    internal fun afterCooldown() { clock.advance(Duration.ofSeconds(60)) }

    internal fun accepted(response: HttpResponse<String>) {
        assertThat(response.statusCode()).isEqualTo(202)
        assertThat(response.headers().allValues("Set-Cookie")).noneMatch { it.startsWith("quarkus-credential=") }
        assertThat(response.headers().firstValue("Cache-Control").orElse("")).contains("no-store")
        assertThat(response.body()).doesNotContain(account.email, account.password, newPassword)
    }

    internal fun credential(): Map<String, String> {
        val login = account.login()
        login.then().statusCode(200)
        assertThat(login.cookies).containsKey("quarkus-credential")
        return login.cookies
    }

    internal fun identity(cookies: Map<String, String>): Response = account.request().cookies(cookies).get("/auth/me")
}
