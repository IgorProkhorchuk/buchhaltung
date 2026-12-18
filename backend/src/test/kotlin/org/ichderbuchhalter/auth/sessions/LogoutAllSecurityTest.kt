package org.ichderbuchhalter.auth.sessions

import io.quarkus.test.common.QuarkusTestResource
import io.quarkus.test.junit.QuarkusTest
import io.quarkus.test.junit.TestProfile
import org.assertj.core.api.Assertions.assertThat
import org.ichderbuchhalter.storage.SqliteTestResource
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

@QuarkusTest
@QuarkusTestResource(SqliteTestResource::class, restrictToAnnotatedClass = true)
@TestProfile(ServerSessionProfile::class)
class LogoutAllSecurityTest : ServerSessionSupport() {
    @ParameterizedTest
    @ValueSource(strings = ["anonymous", "invalid", "revoked", "expired"])
    fun anUnauthenticatedRequestCannotRevokeAnyActiveSession(state: String) {
        val original = signedInBrowser().snapshot()
        val submitted = when (state) {
            "anonymous" -> emptyMap()
            "invalid" -> mapOf("quarkus-credential" to "not-a-real-session")
            "revoked" -> original.also {
                account.request().cookies(it).post("/auth/logout").then().statusCode(204)
                assertRevoked(it)
            }
            "expired" -> original.also {
                advanceSeconds(1800)
                assertRevoked(it)
            }
            else -> error("Unknown scenario: $state")
        }
        val active = signedInBrowser().snapshot()

        val response = account.request().cookies(submitted).post("/auth/logout-all")

        response.then().statusCode(401)
        assertThat(response.cookies).doesNotContainKey("quarkus-credential")
        identity(active).then().statusCode(200)
    }

    @Test
    fun aCrossOriginRequestCannotSignOutAnyDevice() {
        val current = signedInBrowser().snapshot()
        val sibling = signedInBrowser().snapshot()

        val response = account.request("https://unrelated.example").cookies(current).post("/auth/logout-all")

        response.then().statusCode(403)
        assertThat(response.cookies).doesNotContainKey("quarkus-credential")
        identity(current).then().statusCode(200)
        identity(sibling).then().statusCode(200)
    }

    @Test
    fun openingTheLogoutAllAddressCannotSignOutAnyDevice() {
        val current = signedInBrowser().snapshot()
        val sibling = signedInBrowser().snapshot()

        val response = account.request().cookies(current).get("/auth/logout-all")

        assertThat(response.statusCode).isIn(404, 405)
        assertThat(response.cookies).doesNotContainKey("quarkus-credential")
        identity(current).then().statusCode(200)
        identity(sibling).then().statusCode(200)
    }
}
