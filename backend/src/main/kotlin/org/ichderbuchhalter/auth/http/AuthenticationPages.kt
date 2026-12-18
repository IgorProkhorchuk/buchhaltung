package org.ichderbuchhalter.auth.http

import io.quarkus.qute.Location
import io.quarkus.qute.Template
import jakarta.enterprise.context.ApplicationScoped
import jakarta.ws.rs.core.Response
import org.ichderbuchhalter.auth.localization.AuthCopy

@ApplicationScoped
class AuthenticationPages(@Location("auth.qute.html") private val template: Template) {
    fun form(mode: String, language: String, token: String = "", email: String = ""): Response =
        render(mode, AuthCopy.forLanguage(language), "", 200, token, email)

    fun message(copy: AuthCopy, message: String, status: Int): Response = render("message", copy, message, status)

    private fun render(
        mode: String, copy: AuthCopy, message: String, status: Int, token: String = "", email: String = "",
    ): Response = Response.status(status)
        .header("Cache-Control", "no-store")
        .header("Referrer-Policy", "strict-origin")
        .header("X-Content-Type-Options", "nosniff")
        .entity(template.data("mode", mode, "copy", copy, "message", message, "token", token, "email", email).render())
        .type("text/html; charset=UTF-8").build()
}
