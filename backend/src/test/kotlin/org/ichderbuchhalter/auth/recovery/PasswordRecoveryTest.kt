package org.ichderbuchhalter.auth.recovery

import io.quarkus.test.common.QuarkusTestResource
import io.quarkus.test.junit.QuarkusTest
import io.quarkus.test.junit.TestProfile
import org.assertj.core.api.Assertions.assertThat
import org.ichderbuchhalter.storage.SqliteTestResource
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.time.Duration

@QuarkusTest
@QuarkusTestResource(SqliteTestResource::class, restrictToAnnotatedClass = true)
@TestProfile(PasswordRecoveryProfile::class)
class PasswordRecoveryTest : PasswordRecoverySupport() {
    @Test
    fun resettingChangesThePasswordWithoutAutomaticallySigningIn() {
        confirmedAccount()
        val token = issueReset()
        account.login().then().statusCode(200)
        account.login(secret = newPassword).then().statusCode(401)
        val response = reset(token)
        response.then().statusCode(200).header("Cache-Control", org.hamcrest.Matchers.containsString("no-store"))
        assertThat(response.cookies).doesNotContainKey("quarkus-credential")
        assertThat(response.body.asString()).doesNotContain(token, account.password, newPassword)
        account.request().get("/auth/me").then().statusCode(401)
        account.login().then().statusCode(401)
        account.login(secret = newPassword).then().statusCode(200)
    }

    @Test
    fun consumedTokenCannotChangeThePasswordAgain() {
        confirmedAccount()
        val token = issueReset()
        reset(token).then().statusCode(200)
        reset(token, "An attacker replacement password!").then().statusCode(400)
        account.login(secret = newPassword).then().statusCode(200)
        account.login(secret = "An attacker replacement password!").then().statusCode(401)
    }

    @Test
    fun resetTokenIsValidImmediatelyBeforeItsFifteenMinuteDeadline() {
        confirmedAccount()
        val token = issueReset()
        clock.advance(Duration.ofSeconds(899))
        reset(token).then().statusCode(200)
        account.login(secret = newPassword).then().statusCode(200)
    }

    @Test
    fun resetTokenExpiresAtFifteenMinutesExactlyWithoutChangingThePassword() {
        confirmedAccount()
        val token = issueReset()
        clock.advance(Duration.ofMinutes(15))
        reset(token).then().statusCode(400)
        account.login().then().statusCode(200)
        account.login(secret = newPassword).then().statusCode(401)
    }

    @Test
    fun replacementInvalidatesThePreviousTokenAndStartsAFreshLifetime() {
        confirmedAccount()
        val old = issueReset()
        clock.advance(Duration.ofMinutes(14))
        accepted(recover())
        assertThat(mailbox.getMailsSentTo(account.email)).hasSize(2)
        val fresh = resetToken()
        assertThat(fresh).isNotEqualTo(old)
        reset(old).then().statusCode(400)
        clock.advance(Duration.ofMinutes(14))
        reset(fresh).then().statusCode(200)
    }

    @Test
    fun expiredResetCanBeReplacedWithAWorkingToken() {
        confirmedAccount()
        val old = issueReset()
        clock.advance(Duration.ofMinutes(16))
        accepted(recover())
        assertThat(mailbox.getMailsSentTo(account.email)).hasSize(2)
        reset(old).then().statusCode(400)
        reset(resetToken()).then().statusCode(200)
    }

    @Test
    fun suppressedRequestsDoNotExtendCooldownOrReplaceTheDeliveredToken() {
        confirmedAccount()
        val current = issueReset()
        clock.advance(Duration.ofSeconds(59))
        accepted(recover())
        assertThat(mailbox.getMailsSentTo(account.email)).hasSize(1)
        assertThat(resetToken()).isEqualTo(current)
        clock.advance(Duration.ofSeconds(1))
        accepted(recover())
        assertThat(mailbox.getMailsSentTo(account.email)).hasSize(2)
        reset(current).then().statusCode(400)
        reset(resetToken()).then().statusCode(200)
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "too short", "12345678901234", "😀😀😀😀😀😀😀😀", "password\u0000with enough characters"])
    fun invalidPasswordLeavesTheTokenAvailableForACorrectedSubmission(password: String) {
        confirmedAccount()
        val token = issueReset()
        reset(token, password).then().statusCode(400)
        account.login().then().statusCode(200)
        reset(token).then().statusCode(200)
        account.login(secret = newPassword).then().statusCode(200)
    }

    @Test
    fun passwordBeyondBcryptByteLimitIsRejectedWithoutConsumingTheToken() {
        confirmedAccount()
        val token = issueReset()
        reset(token, "x".repeat(73)).then().statusCode(400)
        reset(token, "x".repeat(72)).then().statusCode(200)
        account.login(secret = "x".repeat(72)).then().statusCode(200)
    }

    @Test
    fun multibytePasswordMustFitTheBcryptByteLimit() {
        confirmedAccount()
        val token = issueReset()
        reset(token, "😀".repeat(19)).then().statusCode(400)
        reset(token, "😀".repeat(15)).then().statusCode(200)
        account.login(secret = "😀".repeat(15)).then().statusCode(200)
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "not-a-token", "' OR 1=1 --"])
    fun invalidTokensCannotChangeCredentials(token: String) {
        confirmedAccount()
        reset(token).then().statusCode(400)
        account.login().then().statusCode(200)
        account.login(secret = newPassword).then().statusCode(401)
    }

    @Test
    fun tamperingWithADeliveredTokenDoesNotConsumeTheOriginal() {
        confirmedAccount()
        val token = issueReset()
        reset("$token-tampered").then().statusCode(400)
        reset(token).then().statusCode(200)
    }
}
