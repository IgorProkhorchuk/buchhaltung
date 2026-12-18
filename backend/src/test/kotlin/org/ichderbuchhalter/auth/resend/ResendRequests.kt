package org.ichderbuchhalter.auth.resend

import org.ichderbuchhalter.auth.AuthenticationBrowser
import java.net.http.HttpResponse

/** Bind a real source IP so unrelated tests do not share an IP quota. Forwarded headers are not trusted. */
internal class ResendRequests : AutoCloseable {
    private val browser = AuthenticationBrowser()

    fun resend(
        email: String, language: String = "uk", origin: String = "http://localhost:8081",
        forwardedFor: String? = null, forwardedHost: String? = null,
    ): HttpResponse<String> = browser.post(
        "/auth/resend-verification", mapOf("email" to email, "language" to language), origin, forwardedFor, forwardedHost,
    )

    override fun close() { browser.close() }
}
