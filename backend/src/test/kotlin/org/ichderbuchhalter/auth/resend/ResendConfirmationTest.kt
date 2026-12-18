package org.ichderbuchhalter.auth.resend

import io.quarkus.test.common.QuarkusTestResource
import io.quarkus.test.junit.QuarkusTest
import io.quarkus.test.junit.TestProfile
import org.assertj.core.api.Assertions.assertThat
import org.ichderbuchhalter.storage.SqliteTestResource
import org.junit.jupiter.api.Test
import java.time.Duration

@QuarkusTest
@QuarkusTestResource(SqliteTestResource::class, restrictToAnnotatedClass = true)
@TestProfile(ResendProfile::class)
class ResendConfirmationTest : ResendTestSupport() {
    @Test
    fun resendingReplacesTheTokenWithoutChangingThePasswordOrActivatingAccount() {
        val old = pendingAccount()
        afterCooldown()
        accepted(browser.resend(account.email))
        assertThat(mailbox.getMailsSentTo(account.email)).hasSize(2)
        val fresh = latestToken()
        assertThat(fresh).isNotEqualTo(old)
        account.login().then().statusCode(401)
        account.verify(old).then().statusCode(400)
        account.verify(fresh).then().statusCode(200)
        account.verify(fresh).then().statusCode(400)
        account.login().then().statusCode(200)
    }

    @Test
    fun lostOrExpiredConfirmationCanBeReplacedWithAWorkingLink() {
        val old = pendingAccount()
        clock.advance(Duration.ofHours(25))
        accepted(browser.resend(account.email))
        account.verify(old).then().statusCode(400)
        account.verify(latestToken()).then().statusCode(200)
        account.login().then().statusCode(200)
    }

    @Test
    fun newConfirmationLifetimeStartsAtResendRatherThanOriginalRegistration() {
        pendingAccount()
        clock.advance(Duration.ofHours(23))
        accepted(browser.resend(account.email))
        val fresh = latestToken()
        clock.advance(Duration.ofHours(23))
        account.verify(fresh).then().statusCode(200)
    }

    @Test
    fun replacementTokenExpiresAtTwentyFourHoursExactly() {
        pendingAccount()
        afterCooldown()
        accepted(browser.resend(account.email))
        val fresh = latestToken()
        clock.advance(Duration.ofHours(24))
        account.verify(fresh).then().statusCode(400)
        account.login().then().statusCode(401)
    }

    @Test
    fun initialRegistrationEmailStartsTheSixtySecondCooldown() {
        val old = pendingAccount()
        clock.advance(Duration.ofSeconds(59))
        accepted(browser.resend(account.email))
        assertThat(mailbox.getMailsSentTo(account.email)).hasSize(1)
        clock.advance(Duration.ofSeconds(1))
        accepted(browser.resend(account.email))
        assertThat(mailbox.getMailsSentTo(account.email)).hasSize(2)
        account.verify(old).then().statusCode(400)
        account.verify(latestToken()).then().statusCode(200)
    }

    @Test
    fun suppressedRequestLeavesTheAlreadyDeliveredTokenUsable() {
        val original = pendingAccount()
        accepted(browser.resend(account.email))
        assertThat(mailbox.getMailsSentTo(account.email)).hasSize(1)
        account.verify(original).then().statusCode(200)
    }

    @Test
    fun suppressedResendPreservesTheCurrentTokenAndDoesNotExtendCooldown() {
        pendingAccount()
        afterCooldown()
        accepted(browser.resend(account.email))
        val current = latestToken()
        clock.advance(Duration.ofSeconds(59))
        accepted(browser.resend(account.email))
        assertThat(mailbox.getMailsSentTo(account.email)).hasSize(2)
        assertThat(latestToken()).isEqualTo(current)
        clock.advance(Duration.ofSeconds(1))
        accepted(browser.resend(account.email))
        assertThat(mailbox.getMailsSentTo(account.email)).hasSize(3)
        account.verify(current).then().statusCode(400)
    }

    @Test
    fun requestingConfirmationForOneAccountDoesNotChangeAnotherAccountsToken() {
        pendingAccount()
        val other = org.ichderbuchhalter.auth.AuthenticationRequests(mailbox)
        other.register().then().statusCode(202)
        val otherToken = other.token()
        afterCooldown()
        accepted(browser.resend(account.email))
        assertThat(mailbox.getMailsSentTo(other.email)).hasSize(1)
        other.verify(otherToken).then().statusCode(200)
        account.login().then().statusCode(401)
    }
}
