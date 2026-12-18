package org.ichderbuchhalter.auth.sessions

import io.quarkus.test.common.QuarkusTestResource
import io.quarkus.test.junit.QuarkusTest
import io.quarkus.test.junit.TestProfile
import org.ichderbuchhalter.storage.SqliteTestResource
import org.junit.jupiter.api.Test

@QuarkusTest
@QuarkusTestResource(SqliteTestResource::class, restrictToAnnotatedClass = true)
@TestProfile(ShortServerSessionProfile::class)
class ServerSessionConfigurationTest : ServerSessionSupport() {
    @Test
    fun idleExpirationUsesTheConfiguredDuration() {
        val browser = signedInBrowser()
        advanceSeconds(5)
        assertRevoked(browser.snapshot())
    }

    @Test
    fun absoluteExpirationUsesTheConfiguredDurationDespiteActivity() {
        val browser = signedInBrowser()
        repeat(4) {
            advanceSeconds(4)
            browser.identity().then().statusCode(200)
        }
        advanceSeconds(4)
        assertRevoked(browser.snapshot())
    }
}
