package org.ichderbuchhalter.auth.sessions

import io.quarkus.test.common.QuarkusTestResource
import io.quarkus.test.junit.QuarkusTest
import io.quarkus.test.junit.TestProfile
import org.ichderbuchhalter.storage.SqliteTestResource
import org.junit.jupiter.api.Test

@QuarkusTest
@QuarkusTestResource(SqliteTestResource::class, restrictToAnnotatedClass = true)
@TestProfile(ServerSessionProfile::class)
class ServerSessionTimeoutTest : ServerSessionSupport() {
    @Test
    fun sessionIsUsableImmediatelyBeforeTheIdleDeadline() {
        val browser = signedInBrowser()
        advanceSeconds(1799)
        browser.identity().then().statusCode(200)
    }

    @Test
    fun sessionExpiresAtThirtyMinutesOfInactivityExactly() {
        val browser = signedInBrowser()
        val copy = browser.snapshot()
        advanceSeconds(1800)
        assertRevoked(copy)
        browser.identity().then().statusCode(401)
    }

    @Test
    fun authenticatedActivityMovesTheIdleDeadline() {
        val browser = signedInBrowser()
        advanceSeconds(1200)
        browser.identity().then().statusCode(200)
        advanceSeconds(1200)
        browser.identity().then().statusCode(200)
        advanceSeconds(1800)
        assertRevoked(browser.snapshot())
    }

    @Test
    fun activityInAnotherSessionDoesNotExtendTheFirstSessionsIdleDeadline() {
        val first = signedInBrowser()
        val second = signedInBrowser()
        advanceSeconds(1200)
        second.identity().then().statusCode(200)
        advanceSeconds(600)
        assertRevoked(first.snapshot())
        second.identity().then().statusCode(200)
    }

    @Test
    fun aLaterLoginHasItsOwnIdleDeadline() {
        val first = signedInBrowser()
        advanceSeconds(1200)
        val second = signedInBrowser()
        advanceSeconds(600)
        assertRevoked(first.snapshot())
        second.identity().then().statusCode(200)
    }

    @Test
    fun expiredSessionCannotBeRevivedByReplayingItOrLoggingInAgain() {
        val browser = signedInBrowser()
        val old = browser.snapshot()
        advanceSeconds(1800)
        assertRevoked(old)
        advanceSeconds(1)
        assertRevoked(old)
        val fresh = signedInBrowser()
        fresh.identity().then().statusCode(200)
        assertRevoked(old)
        account.request().cookies(old).get("/auth/login").then().statusCode(200)
    }

    @Test
    fun activityAndCookieRenewalCannotExtendTheEightHourAbsoluteDeadline() {
        val browser = signedInBrowser()
        val original = browser.snapshot()
        repeat(23) {
            advanceSeconds(1200)
            browser.identity().then().statusCode(200)
        }
        advanceSeconds(1199)
        browser.identity().then().statusCode(200)
        val latest = browser.snapshot()
        advanceSeconds(1)
        assertRevoked(original)
        assertRevoked(latest)
        val fresh = signedInBrowser()
        fresh.identity().then().statusCode(200)
        assertRevoked(latest)
    }

    @Test
    fun eachLoginHasItsOwnAbsoluteDeadline() {
        val first = signedInBrowser()
        repeat(12) {
            advanceSeconds(1200)
            first.identity().then().statusCode(200)
        }
        val second = signedInBrowser()
        repeat(11) {
            advanceSeconds(1200)
            first.identity().then().statusCode(200)
            second.identity().then().statusCode(200)
        }
        advanceSeconds(1200)
        assertRevoked(first.snapshot())
        second.identity().then().statusCode(200)
    }
}
