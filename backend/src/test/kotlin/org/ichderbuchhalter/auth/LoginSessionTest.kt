package org.ichderbuchhalter.auth

import io.quarkus.mailer.MockMailbox
import io.quarkus.test.common.QuarkusTestResource
import io.quarkus.test.junit.QuarkusTest
import org.ichderbuchhalter.storage.SqliteTestResource
import io.quarkus.test.junit.TestProfile
import jakarta.inject.Inject
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@QuarkusTest
@QuarkusTestResource(SqliteTestResource::class, restrictToAnnotatedClass = true)
@TestProfile(AuthenticationProfile::class)
class LoginSessionTest {
    @Inject
    lateinit var mailbox: MockMailbox
    private lateinit var client: AuthenticationRequests

    @BeforeEach
    fun prepareIndependentBrowser() {
        mailbox.clear()
        client = AuthenticationRequests(mailbox)
    }

    @Test
    fun anonymousRequestCannotReadAccountIdentity() {
        client.request().get("/auth/me").then().statusCode(401)
    }

    @Test
    fun confirmedAccountReceivesHttpOnlyCookieAndCanReadItsIdentity() {
        client.activate()
        val response = client.login()
        response.then().statusCode(200)
        val cookie = response.detailedCookies.get("quarkus-credential")
        assertThat(cookie).isNotNull()
        assertThat(cookie.isHttpOnly).isTrue()
        assertThat(cookie.sameSite).isEqualToIgnoringCase("Lax")
        assertThat(cookie.path).isEqualTo("/")
        assertThat(response.body.asString()).doesNotContain(client.password)
        client.request().cookies(response.cookies).get("/auth/me").then()
            .statusCode(200).body("email", org.hamcrest.CoreMatchers.`is`(client.email))
    }

    @Test
    fun wrongPasswordAndUnknownAccountHaveTheSameDenialResponseWithoutACredentialCookie() {
        client.activate()
        val wrongPassword = client.login(secret = "This is the wrong password!")
        val unknownAccount = client.login(address = "unknown-${client.email}")
        wrongPassword.then().statusCode(401)
        unknownAccount.then().statusCode(401)
        assertThat(wrongPassword.cookies).doesNotContainKey("quarkus-credential")
        assertThat(unknownAccount.cookies).doesNotContainKey("quarkus-credential")
        assertThat(wrongPassword.body.asString()).isEqualTo(unknownAccount.body.asString())
    }

    @Test
    fun tamperedCredentialCookieCannotAuthenticate() {
        val cookies = client.session()
        client.request().cookie("quarkus-credential", "tampered-${cookies.getValue("quarkus-credential")}")
            .get("/auth/me").then().statusCode(401)
    }

    @Test
    fun logoutExpiresTheBrowserCredentialAndLeavesAnonymousAccessDenied() {
        val cookies = client.session()
        val response = client.request().cookies(cookies).post("/auth/logout")
        response.then().statusCode(204)
        val expired = response.detailedCookies.get("quarkus-credential")
        assertThat(expired).isNotNull()
        assertThat(expired.maxAge).isZero()
        assertThat(expired.path).isEqualTo("/")
        client.request().get("/auth/me").then().statusCode(401)
    }

    @Test
    fun crossOriginLoginCannotCreateACredentialCookie() {
        client.activate()
        val response = client.request("https://unrelated.example")
            .formParam("j_username", client.email).formParam("j_password", client.password)
            .post("/j_security_check")
        response.then().statusCode(403)
        assertThat(response.cookies).doesNotContainKey("quarkus-credential")
    }

    @Test
    fun crossOriginLogoutIsRejectedWithoutClearingTheCredential() {
        val cookies = client.session()
        val response = client.request("https://unrelated.example").cookies(cookies).post("/auth/logout")
        response.then().statusCode(403)
        assertThat(response.cookies).doesNotContainKey("quarkus-credential")
        client.request().cookies(cookies).get("/auth/me").then().statusCode(200)
    }

    @Test
    fun getRequestCannotLogTheUserOut() {
        val cookies = client.session()
        val response = client.request().cookies(cookies).get("/auth/logout")
        assertThat(response.statusCode).isIn(404, 405)
        assertThat(response.cookies).doesNotContainKey("quarkus-credential")
        client.request().cookies(cookies).get("/auth/me").then().statusCode(200)
    }
}
