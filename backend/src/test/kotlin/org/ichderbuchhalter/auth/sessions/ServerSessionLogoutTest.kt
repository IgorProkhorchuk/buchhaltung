package org.ichderbuchhalter.auth.sessions

import io.quarkus.test.common.QuarkusTestResource
import io.quarkus.test.junit.QuarkusTest
import io.quarkus.test.junit.TestProfile
import org.assertj.core.api.Assertions.assertThat
import org.ichderbuchhalter.auth.AuthenticationRequests
import org.ichderbuchhalter.storage.SqliteTestResource
import org.junit.jupiter.api.Test

@QuarkusTest
@QuarkusTestResource(SqliteTestResource::class, restrictToAnnotatedClass = true)
@TestProfile(ServerSessionProfile::class)
class ServerSessionLogoutTest : ServerSessionSupport() {
    @Test
    fun logoutInvalidatesACopiedCookieOnTheServer() {
        val browser = signedInBrowser()
        val stolen = browser.snapshot()
        identity(stolen).then().statusCode(200)
        val response = browser.logout()
        response.then().statusCode(204)
        val expired = response.detailedCookies.get("quarkus-credential")
        assertThat(expired.maxAge).isZero()
        assertRevoked(stolen)
        browser.identity().then().statusCode(401)
    }

    @Test
    fun loggingOutOneBrowserLeavesTheOtherBrowserSignedIn() {
        val first = signedInBrowser()
        val second = signedInBrowser()
        val firstCopy = first.snapshot()
        assertThat(credential(second.snapshot())).isNotEqualTo(credential(firstCopy))
        first.logout().then().statusCode(204)
        assertRevoked(firstCopy)
        second.identity().then().statusCode(200)
    }

    @Test
    fun loggingInAgainCannotReviveARevokedSession() {
        val first = signedInBrowser()
        val old = first.snapshot()
        first.logout().then().statusCode(204)
        val fresh = signedInBrowser()
        assertThat(credential(fresh.snapshot())).isNotEqualTo(credential(old))
        fresh.identity().then().statusCode(200)
        assertRevoked(old)
    }

    @Test
    fun loggingOutOneAccountDoesNotAffectAnotherAccount() {
        val browser = signedInBrowser()
        val copy = browser.snapshot()
        val other = AuthenticationRequests(mailbox)
        val otherCookies = other.session()
        browser.logout().then().statusCode(204)
        assertRevoked(copy)
        other.request().cookies(otherCookies).get("/auth/me").then().statusCode(200)
    }

    @Test
    fun revokedCookieDoesNotBlockPublicLearningOrAuthenticationForms() {
        val browser = signedInBrowser()
        val old = browser.snapshot()
        browser.logout().then().statusCode(204)
        assertRevoked(old)
        listOf("/", "/auth/login", "/auth/register", "/auth/forgot-password", "/auth/resend-verification").forEach {
            account.request().cookies(old).get(it).then().statusCode(200)
        }
    }

    @Test
    fun failedLoginDoesNotRevokeAnExistingSessionOrIssueAnotherCredential() {
        val browser = signedInBrowser()
        val old = browser.snapshot()
        val failed = browser.login("An incorrect but sufficiently long password!")
        failed.then().statusCode(401)
        assertThat(failed.cookies).doesNotContainKey("quarkus-credential")
        identity(old).then().statusCode(200)
        browser.identity().then().statusCode(200)
    }

    @Test
    fun crossOriginLogoutDoesNotRevokeTheSession() {
        val browser = signedInBrowser()
        val copy = browser.snapshot()
        browser.logout("https://unrelated.example").then().statusCode(403)
        identity(copy).then().statusCode(200)
    }

    @Test
    fun getRequestCannotRevokeASession() {
        val browser = signedInBrowser()
        val old = browser.snapshot()
        val response = account.request().cookies(old).get("/auth/logout")
        assertThat(response.statusCode).isIn(404, 405)
        identity(old).then().statusCode(200)
    }
}
