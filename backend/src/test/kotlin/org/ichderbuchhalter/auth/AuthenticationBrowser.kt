package org.ichderbuchhalter.auth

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

/** Use real, distinct source IPs to isolate quotas; never simulate an IP with forwarded headers. */
internal class AuthenticationBrowser : AutoCloseable {
    private val addressNumber = nextAddress.incrementAndGet()
    private val http = HttpClient.newBuilder()
        .localAddress(InetAddress.getByAddress(byteArrayOf(127, 2, (addressNumber shr 8).toByte(), addressNumber.toByte())))
        .connectTimeout(Duration.ofSeconds(5)).followRedirects(HttpClient.Redirect.NEVER).build()

    fun post(
        path: String, fields: Map<String, String>, origin: String = "http://localhost:8081",
        forwardedFor: String? = null, forwardedHost: String? = null,
        cookies: Map<String, String> = emptyMap(),
    ): HttpResponse<String> {
        val body = fields.entries.joinToString("&") { "${it.key}=${URLEncoder.encode(it.value, UTF_8)}" }
        val request = HttpRequest.newBuilder(URI("${RestAssured.baseURI}:${RestAssured.port}$path"))
            .timeout(Duration.ofSeconds(20))
            .header("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
            .header("Origin", origin)
        forwardedFor?.let { request.header("X-Forwarded-For", it) }
        forwardedHost?.let { request.header("X-Forwarded-Host", it) }
        if (cookies.isNotEmpty()) request.header("Cookie", cookies.entries.joinToString("; ") { "${it.key}=${it.value}" })
        return http.send(request.POST(HttpRequest.BodyPublishers.ofString(body, UTF_8)).build(), HttpResponse.BodyHandlers.ofString(UTF_8))
    }

    override fun close() { http.close() }

    companion object {
        private val nextAddress = AtomicInteger()
    }
}
