package org.ichderbuchhalter.auth.resend

import io.restassured.RestAssured
import java.net.InetAddress
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets.UTF_8
import java.time.Duration
import java.util.concurrent.atomic.AtomicInteger

/** Bind a real source IP so unrelated tests do not share an IP quota. Forwarded headers are not trusted. */
internal class ResendRequests : AutoCloseable {
    private val addressNumber = nextAddress.incrementAndGet()
    private val http = HttpClient.newBuilder()
        .localAddress(InetAddress.getByAddress(byteArrayOf(127, 2, (addressNumber shr 8).toByte(), addressNumber.toByte())))
        .connectTimeout(Duration.ofSeconds(5)).followRedirects(HttpClient.Redirect.NEVER).build()

    fun resend(
        email: String, language: String = "uk", origin: String = "http://localhost:8081",
        forwardedFor: String? = null, forwardedHost: String? = null,
    ): HttpResponse<String> {
        val body = mapOf("email" to email, "language" to language).entries.joinToString("&") {
            "${it.key}=${URLEncoder.encode(it.value, UTF_8)}"
        }
        val request = HttpRequest.newBuilder(URI("${RestAssured.baseURI}:${RestAssured.port}/auth/resend-verification"))
            .timeout(Duration.ofSeconds(20))
            .header("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
            .header("Origin", origin)
        forwardedFor?.let { request.header("X-Forwarded-For", it) }
        forwardedHost?.let { request.header("X-Forwarded-Host", it) }
        return http.send(request.POST(HttpRequest.BodyPublishers.ofString(body, UTF_8)).build(), HttpResponse.BodyHandlers.ofString(UTF_8))
    }

    override fun close() { http.close() }

    companion object {
        private val nextAddress = AtomicInteger()
    }
}
