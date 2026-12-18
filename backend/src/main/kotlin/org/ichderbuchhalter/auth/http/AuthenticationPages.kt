package org.ichderbuchhalter.auth.http

import io.quarkus.qute.Location
import io.quarkus.qute.Template
import jakarta.enterprise.context.ApplicationScoped
import jakarta.ws.rs.core.Response
import org.ichderbuchhalter.auth.application.EmailRequestOutcome
import org.ichderbuchhalter.auth.localization.AuthCopy
import java.time.Duration

@ApplicationScoped
class AuthenticationPages(@Location("auth.qute.html") private val template: Template) {
    fun form(mode: String, language: String, token: String = "", email: String = ""): Response =
        render(mode, AuthCopy.forLanguage(language), "", 200, token, email)

    fun message(copy: AuthCopy, message: String, status: Int, title: String = copy.verifyTitle): Response =
        render("message", copy, message, status, title = title)

    fun passwordReset(language: String, token: String, message: String = "", status: Int = 200): Response =
        render("reset", AuthCopy.forLanguage(language), message, status, token)

    fun emailRequest(
        copy: AuthCopy, outcome: EmailRequestOutcome, accepted: String, title: String = copy.verifyTitle,
    ): Response = when (outcome) {
        EmailRequestOutcome.Accepted -> message(copy, accepted, 202, title)
        EmailRequestOutcome.InvalidEmail -> message(copy, copy.invalidEmail, 400, title)
        is EmailRequestOutcome.Limited -> limited(copy, outcome.retryAfter, title)
    }

    fun limited(copy: AuthCopy, retryAfter: Duration, title: String): Response =
        Response.fromResponse(message(copy, copy.tooManyRequests, 429, title))
            .header("Retry-After", retryAfter.toSeconds() + if (retryAfter.nano > 0) 1 else 0).build()

    private fun render(
        mode: String, copy: AuthCopy, message: String, status: Int, token: String = "", email: String = "",
        title: String = copy.verifyTitle,
    ): Response = Response.status(status)
        .header("Cache-Control", "no-store")
        .header("Referrer-Policy", "strict-origin")
        .header("X-Content-Type-Options", "nosniff")
        .entity(template.data("mode", mode, "copy", copy, "message", message, "token", token, "email", email)
            .data("title", title).render())
        .type("text/html; charset=UTF-8").build()
}
