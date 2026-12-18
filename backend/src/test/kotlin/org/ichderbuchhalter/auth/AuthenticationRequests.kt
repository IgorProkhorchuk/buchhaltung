package org.ichderbuchhalter.auth

import io.quarkus.mailer.Mail
import io.quarkus.mailer.MockMailbox
import io.restassured.RestAssured.given
import io.restassured.response.Response
import io.restassured.specification.RequestSpecification
import org.assertj.core.api.Assertions.assertThat
import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets.UTF_8
import java.util.UUID

/** HTTP contract: register/verify/logout are POSTs; opening the emailed URL does not activate an account. */
internal class AuthenticationRequests(private val mailbox: MockMailbox) {
    val email = "learner-${UUID.randomUUID()}@example.test"
    val password = "A long learning password 2026!"

    fun request(origin: String = "http://localhost:8081"): RequestSpecification = given()
        .redirects().follow(false)
        .contentType("application/x-www-form-urlencoded; charset=UTF-8")
        .header("Origin", origin)

    fun register(address: String = email, secret: String = password, language: String = "uk"): Response = request()
        .formParam("email", address)
        .formParam("password", secret)
        .formParam("language", language)
        .post("/auth/register")

    fun verificationLink(): URI {
        val messages = mailbox.getMailsSentTo(email)
        assertThat(messages).hasSize(1)
        return verificationLink(messages.single())
    }

    fun verificationLink(mail: Mail): URI {
        assertThat(mail.subject).isNotBlank()
        assertThat(mail.text).doesNotContain(password)
        val links = Regex("https?://[^\\s<>\"']+").findAll(mail.text).map { URI(it.value) }.toList()
        return links.single { it.path == "/auth/verify" }
    }

    fun token(link: URI = verificationLink()): String = link.rawQuery.split("&")
        .map { it.split("=", limit = 2) }
        .single { it.first() == "token" }
        .let { URLDecoder.decode(it[1], UTF_8) }

    fun verify(value: String = token()): Response = request()
        .formParam("token", value).post("/auth/verify")

    fun login(address: String = email, secret: String = password): Response = request()
        .formParam("j_username", address)
        .formParam("j_password", secret)
        .post("/j_security_check")

    fun activate() {
        register().then().statusCode(202)
        verify().then().statusCode(200)
    }

    fun session(): Map<String, String> {
        activate()
        val response = login()
        response.then().statusCode(200)
        assertThat(response.cookies).containsKey("quarkus-credential")
        return response.cookies
    }
}
