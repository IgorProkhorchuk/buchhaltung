package org.ichderbuchhalter.auth.recovery

import io.quarkus.test.common.QuarkusTestResource
import io.quarkus.test.junit.QuarkusTest
import io.quarkus.test.junit.TestProfile
import org.assertj.core.api.Assertions.assertThat
import org.ichderbuchhalter.storage.SqliteTestResource
import org.junit.jupiter.api.Test
import java.time.Duration

@QuarkusTest
@QuarkusTestResource(SqliteTestResource::class, restrictToAnnotatedClass = true)
@TestProfile(PasswordRecoveryProfile::class)
class PasswordResetSessionRevocationTest : PasswordRecoverySupport() {
    @Test
    fun successfulResetRevokesCookiesFromEveryPreviouslySignedInBrowser() {
        confirmedAccount()
        val firstBrowser = credential()
        val secondBrowser = credential()
        identity(firstBrowser).then().statusCode(200)
        identity(secondBrowser).then().statusCode(200)
        val token = issueReset()
        reset(token).then().statusCode(200)
        identity(firstBrowser).then().statusCode(401)
        identity(secondBrowser).then().statusCode(401)
        account.request().cookies(firstBrowser).get("/auth/account").then().statusCode(401)
        account.request().cookies(secondBrowser).get("/auth/account").then().statusCode(401)
        val fresh = account.login(secret = newPassword)
        fresh.then().statusCode(200)
        identity(fresh.cookies).then().statusCode(200)
        identity(firstBrowser).then().statusCode(401)
    }

    @Test
    fun requestingRecoveryDoesNotRevokeExistingSessions() {
        confirmedAccount()
        val cookies = credential()
        issueReset()
        identity(cookies).then().statusCode(200)
        account.login().then().statusCode(200)
    }

    @Test
    fun invalidTokenDoesNotRevokeSessionsOrChangeCredentials() {
        confirmedAccount()
        val cookies = credential()
        reset("invalid-token").then().statusCode(400)
        identity(cookies).then().statusCode(200)
        account.login().then().statusCode(200)
    }

    @Test
    fun expiredTokenDoesNotRevokeSessionsOrChangeCredentials() {
        confirmedAccount()
        val cookies = credential()
        val token = issueReset()
        clock.advance(Duration.ofMinutes(15))
        reset(token).then().statusCode(400)
        identity(cookies).then().statusCode(200)
        account.login().then().statusCode(200)
    }

    @Test
    fun rejectedPasswordPreservesSessionsAndAllowsCorrectionWithTheSameToken() {
        confirmedAccount()
        val cookies = credential()
        val token = issueReset()
        reset(token, "too short").then().statusCode(400)
        identity(cookies).then().statusCode(200)
        reset(token).then().statusCode(200)
        identity(cookies).then().statusCode(401)
    }

    @Test
    fun crossOriginResetDoesNotRevokeSessionsOrConsumeTheToken() {
        confirmedAccount()
        val cookies = credential()
        val token = issueReset()
        reset(token, origin = "https://unrelated.example").then().statusCode(403)
        identity(cookies).then().statusCode(200)
        reset(token).then().statusCode(200)
        identity(cookies).then().statusCode(401)
    }

    @Test
    fun replayingAConsumedTokenDoesNotRevokeTheNewSession() {
        confirmedAccount()
        val token = issueReset()
        reset(token).then().statusCode(200)
        val fresh = account.login(secret = newPassword)
        fresh.then().statusCode(200)
        reset(token).then().statusCode(400)
        identity(fresh.cookies).then().statusCode(200)
    }

    @Test
    fun aSecondResetRevokesSessionsCreatedAfterTheFirstReset() {
        confirmedAccount()
        val originalCookies = credential()
        reset(issueReset()).then().statusCode(200)
        val middle = account.login(secret = newPassword)
        middle.then().statusCode(200)
        afterCooldown()
        accepted(recover())
        val lastPassword = "The final learning password 2026!"
        reset(resetToken(), lastPassword).then().statusCode(200)
        identity(originalCookies).then().statusCode(401)
        identity(middle.cookies).then().statusCode(401)
        account.login(secret = newPassword).then().statusCode(401)
        val latest = account.login(secret = lastPassword)
        latest.then().statusCode(200)
        identity(latest.cookies).then().statusCode(200)
        assertThat(latest.cookies).containsKey("quarkus-credential")
    }
}
