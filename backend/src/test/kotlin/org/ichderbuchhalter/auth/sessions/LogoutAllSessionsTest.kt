package org.ichderbuchhalter.auth.sessions

import io.quarkus.test.common.QuarkusTestResource
import io.quarkus.test.junit.QuarkusTest
import io.quarkus.test.junit.TestProfile
import org.assertj.core.api.Assertions.assertThat
import org.ichderbuchhalter.auth.AuthenticationRequests
import org.ichderbuchhalter.storage.SqliteTestResource
import org.junit.jupiter.api.Test
import java.net.URI

@QuarkusTest
@QuarkusTestResource(SqliteTestResource::class, restrictToAnnotatedClass = true)
@TestProfile(ServerSessionProfile::class)
class LogoutAllSessionsTest : ServerSessionSupport() {
    @Test
    fun signingOutEverywhereRevokesTheCurrentSessionOtherDevicesAndCopiedCookies() {
        val sessions = List(3) { signedInBrowser().snapshot() }
        sessions.forEach { identity(it).then().statusCode(200) }

        val response = account.request().cookies(sessions.first()).post("/auth/logout-all")

        response.then().statusCode(204).header("Cache-Control", "no-store")
        val expired = response.detailedCookies.get("quarkus-credential")
        assertThat(expired).isNotNull()
        assertThat(expired.maxAge).isZero()
        assertThat(expired.path).isEqualTo("/")
        sessions.forEach(::assertRevoked)
        assertRevoked(sessions.first() + response.cookies)
    }

    @Test
    fun signingOutEverywhereLeavesOtherAccountsSignedIn() {
        val current = signedInBrowser().snapshot()
        val sibling = signedInBrowser().snapshot()
        val other = AuthenticationRequests(mailbox)
        val otherSessions = listOf(other.session(), other.login().also { it.then().statusCode(200) }.cookies)

        account.request().cookies(current).post("/auth/logout-all").then().statusCode(204)

        assertRevoked(current)
        assertRevoked(sibling)
        otherSessions.forEach { other.request().cookies(it).get("/auth/me").then()
            .statusCode(200).body("email", org.hamcrest.CoreMatchers.`is`(other.email)) }
    }

    @Test
    fun aFreshLoginUsesTheSamePasswordAndOldCookiesCannotRevokeItsSession() {
        val old = signedInBrowser().snapshot()
        val sibling = signedInBrowser().snapshot()
        account.request().cookies(old).post("/auth/logout-all").then().statusCode(204)

        val fresh = account.login()
        fresh.then().statusCode(200)
        assertThat(credential(fresh.cookies)).isNotEqualTo(credential(old))
        identity(fresh.cookies).then().statusCode(200)
        listOf(old, sibling).forEach { cookies ->
            account.request().cookies(cookies).post("/auth/logout-all").then().statusCode(401)
            assertRevoked(cookies)
        }
        identity(fresh.cookies).then().statusCode(200)
    }

    @Test
    fun aSubmittedEmailCannotChangeWhichAccountIsSignedOut() {
        val current = signedInBrowser().snapshot()
        val sibling = signedInBrowser().snapshot()
        val other = AuthenticationRequests(mailbox)
        val otherCookie = other.session()

        account.request().cookies(current).formParam("email", other.email)
            .post("/auth/logout-all").then().statusCode(204)

        assertRevoked(current)
        assertRevoked(sibling)
        other.request().cookies(otherCookie).get("/auth/me").then().statusCode(200)
    }

    @Test
    fun cookiesRevokedBySigningOutEverywhereDoNotBlockPublicPages() {
        val current = signedInBrowser().snapshot()
        val sibling = signedInBrowser().snapshot()
        account.request().cookies(current).post("/auth/logout-all").then().statusCode(204)

        listOf(current, sibling).forEach { cookies ->
            assertRevoked(cookies)
            listOf("/", "/auth/login", "/auth/register", "/auth/forgot-password", "/auth/resend-verification")
                .forEach { account.request().cookies(cookies).get(it).then().statusCode(200) }
        }
    }

    @Test
    fun signingOutEverywhereDoesNotConsumeAnAlreadyIssuedPasswordResetLink() {
        val current = signedInBrowser().snapshot()
        val sibling = signedInBrowser().snapshot()
        account.request().formParam("email", account.email).post("/auth/forgot-password").then().statusCode(202)
        val link = Regex("https?://[^\\s<>\"']+").findAll(mailbox.getMailsSentTo(account.email).single().text)
            .map { URI(it.value) }.single { it.path == "/auth/reset-password" }
        account.request().cookies(current).post("/auth/logout-all").then().statusCode(204)

        val password = "A new password after signing out everywhere!"
        account.request().formParam("token", account.token(link)).formParam("password", password)
            .post("/auth/reset-password").then().statusCode(200)

        assertRevoked(current)
        assertRevoked(sibling)
        account.login().then().statusCode(401)
        val fresh = account.login(secret = password)
        fresh.then().statusCode(200)
        identity(fresh.cookies).then().statusCode(200)
    }
}
