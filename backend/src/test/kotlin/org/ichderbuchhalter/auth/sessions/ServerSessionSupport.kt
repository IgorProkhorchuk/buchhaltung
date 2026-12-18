package org.ichderbuchhalter.auth.sessions

import io.quarkus.mailer.MockMailbox
import io.restassured.response.Response
import jakarta.inject.Inject
import org.assertj.core.api.Assertions.assertThat
import org.ichderbuchhalter.auth.AuthenticationRequests
import org.ichderbuchhalter.auth.AuthenticationTestClock
import org.junit.jupiter.api.BeforeEach
import java.net.URI
import java.time.Duration

abstract class ServerSessionSupport {
    @Inject
    lateinit var mailbox: MockMailbox
    @Inject
    lateinit var clock: AuthenticationTestClock
    internal lateinit var account: AuthenticationRequests

    @BeforeEach
    fun prepareIndependentSessionScenario() {
        clock.reset()
        mailbox.clear()
        account = AuthenticationRequests(mailbox)
        account.activate()
        mailbox.clear()
    }

    internal fun signedInBrowser(): SessionBrowser = SessionBrowser(account).also { it.login().then().statusCode(200) }

    internal fun identity(cookies: Map<String, String>): Response = account.request().cookies(cookies).get("/auth/me")

    internal fun assertRevoked(cookies: Map<String, String>) {
        identity(cookies).then().statusCode(401)
        account.request().cookies(cookies).get("/auth/account").then().statusCode(401)
    }

    internal fun advanceSeconds(seconds: Long) { clock.advance(Duration.ofSeconds(seconds)) }

    internal fun resetPassword(password: String): Response {
        account.request().formParam("email", account.email).post("/auth/forgot-password").then().statusCode(202)
        val text = mailbox.getMailsSentTo(account.email).single().text
        val link = Regex("https?://[^\\s<>\"']+").findAll(text).map { URI(it.value) }
            .single { it.path == "/auth/reset-password" }
        val response = account.request().formParam("token", account.token(link)).formParam("password", password)
            .post("/auth/reset-password")
        response.then().statusCode(200)
        return response
    }

    internal fun credential(cookies: Map<String, String>): String {
        assertThat(cookies).containsKey("quarkus-credential")
        return cookies.getValue("quarkus-credential")
    }
}
