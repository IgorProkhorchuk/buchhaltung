package org.ichderbuchhalter.auth.resend

import io.quarkus.mailer.MockMailbox
import jakarta.inject.Inject
import org.assertj.core.api.Assertions.assertThat
import org.ichderbuchhalter.auth.AuthenticationRequests
import org.ichderbuchhalter.auth.AuthenticationTestClock
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import java.net.http.HttpResponse
import java.time.Duration

abstract class ResendTestSupport {
    @Inject
    lateinit var mailbox: MockMailbox
    @Inject
    lateinit var clock: AuthenticationTestClock
    internal lateinit var account: AuthenticationRequests
    internal lateinit var browser: ResendRequests

    @BeforeEach
    fun prepareIndependentResendScenario() {
        clock.reset()
        mailbox.clear()
        account = AuthenticationRequests(mailbox)
        browser = ResendRequests()
    }

    @AfterEach
    fun closeBrowser() { browser.close() }

    internal fun pendingAccount(): String {
        account.register().then().statusCode(202)
        return account.token()
    }

    internal fun afterCooldown() { clock.advance(Duration.ofSeconds(60)) }

    internal fun latestToken(): String = account.token(account.verificationLink(mailbox.getMailsSentTo(account.email).last()))

    internal fun accepted(response: HttpResponse<String>) {
        assertThat(response.statusCode()).isEqualTo(202)
        assertThat(response.headers().allValues("Set-Cookie")).noneMatch { it.startsWith("quarkus-credential=") }
        assertThat(response.body()).doesNotContain(account.email, account.password)
        assertThat(response.headers().firstValue("Cache-Control").orElse("")).contains("no-store")
    }
}
