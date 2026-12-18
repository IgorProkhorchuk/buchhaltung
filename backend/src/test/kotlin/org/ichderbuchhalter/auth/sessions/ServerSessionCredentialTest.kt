package org.ichderbuchhalter.auth.sessions

import io.quarkus.test.common.QuarkusTestResource
import io.quarkus.test.junit.QuarkusTest
import io.quarkus.test.junit.TestProfile
import jakarta.inject.Inject
import org.assertj.core.api.Assertions.assertThat
import org.ichderbuchhalter.auth.AuthenticationRequests
import org.ichderbuchhalter.storage.SqliteTestResource
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.security.MessageDigest
import java.util.HexFormat
import javax.sql.DataSource

@QuarkusTest
@QuarkusTestResource(SqliteTestResource::class, restrictToAnnotatedClass = true)
@TestProfile(ServerSessionProfile::class)
class ServerSessionCredentialTest : ServerSessionSupport() {
    @Inject
    lateinit var datasource: DataSource

    @Test
    fun successfulLoginPersistsOnlyTheHashOfAnOpaqueCredential() {
        val browser = signedInBrowser()
        val token = credential(browser.snapshot())
        assertThat(token.length).isGreaterThanOrEqualTo(43)
        assertThat(token).doesNotContain(account.email, account.password)
        val values = SessionDatabaseSnapshot(datasource).values()
        assertThat(values).contains(hash(token)).doesNotContain(token)
        val response = browser.identity()
        response.then().statusCode(200).body("email", org.hamcrest.CoreMatchers.`is`(account.email))
        assertThat(response.body.asString()).doesNotContain(token)
    }

    @Test
    fun independentLoginsPersistDifferentSessionCredentials() {
        val first = signedInBrowser()
        val second = signedInBrowser()
        val one = credential(first.snapshot())
        val two = credential(second.snapshot())
        assertThat(two).isNotEqualTo(one)
        assertThat(SessionDatabaseSnapshot(datasource).values()).contains(hash(one), hash(two)).doesNotContain(one, two)
        first.identity().then().statusCode(200)
        second.identity().then().statusCode(200)
    }

    @Test
    fun aDatabaseHashCannotBeReplayedAsTheBrowserCredential() {
        val browser = signedInBrowser()
        val token = credential(browser.snapshot())
        assertThat(SessionDatabaseSnapshot(datasource).values()).contains(hash(token))
        account.request().cookie("quarkus-credential", hash(token)).get("/auth/me").then().statusCode(401)
        browser.identity().then().statusCode(200)
    }

    @Test
    fun authenticationCookieIsHttpOnlyHostScopedAndSameSiteLax() {
        val response = SessionBrowser(account).login()
        response.then().statusCode(200)
        val cookie = response.detailedCookies.get("quarkus-credential")
        assertThat(cookie).isNotNull()
        assertThat(cookie.isHttpOnly).isTrue()
        assertThat(cookie.sameSite).isEqualToIgnoringCase("Lax")
        assertThat(cookie.path).isEqualTo("/")
        assertThat(cookie.domain).isNull()
    }

    @Test
    fun successfulLoginDoesNotAcceptAnAttackerChosenCookie() {
        val attackerChosen = "attacker-chosen-" + "x".repeat(43)
        val response = account.request().cookie("quarkus-credential", attackerChosen)
            .formParam("j_username", account.email).formParam("j_password", account.password).post("/j_security_check")
        response.then().statusCode(200)
        assertThat(credential(response.cookies)).isNotEqualTo(attackerChosen)
        account.request().cookie("quarkus-credential", attackerChosen).get("/auth/me").then().statusCode(401)
        identity(response.cookies).then().statusCode(200)
    }

    @Test
    fun reauthenticationReplacesThePresentedSessionWithoutRevokingAnotherBrowser() {
        val first = signedInBrowser()
        val second = signedInBrowser()
        val old = first.snapshot()
        first.login().then().statusCode(200)
        assertThat(credential(first.snapshot())).isNotEqualTo(credential(old))
        assertRevoked(old)
        first.identity().then().statusCode(200)
        second.identity().then().statusCode(200)
    }

    @ParameterizedTest
    @ValueSource(strings = ["not-a-session", "' OR 1=1 --", "a.fake.jwt"])
    fun invalidCredentialsDoNotAuthenticateOrInvalidateAValidSession(token: String) {
        val browser = signedInBrowser()
        account.request().cookie("quarkus-credential", token).get("/auth/me").then().statusCode(401)
        browser.identity().then().statusCode(200)
    }

    @Test
    fun unconfirmedAccountDoesNotReceiveASessionCredential() {
        val pending = AuthenticationRequests(mailbox)
        pending.register().then().statusCode(202)
        val response = pending.login()
        response.then().statusCode(401)
        assertThat(response.cookies).doesNotContainKey("quarkus-credential")
    }

    private fun hash(token: String): String =
        HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.toByteArray(Charsets.UTF_8)))
}
