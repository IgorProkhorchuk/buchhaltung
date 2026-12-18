package org.ichderbuchhalter.auth.resend

import io.quarkus.test.common.QuarkusTestResource
import io.quarkus.test.junit.QuarkusTest
import io.quarkus.test.junit.TestProfile
import jakarta.inject.Inject
import org.assertj.core.api.Assertions.assertThat
import org.ichderbuchhalter.storage.SqliteTestResource
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@QuarkusTest
@QuarkusTestResource(SqliteTestResource::class, restrictToAnnotatedClass = true)
@TestProfile(ResendDeliveryFailureProfile::class)
class ResendConfirmationDeliveryFailureTest : ResendTestSupport() {
    @Inject
    lateinit var delivery: FailingVerificationEmails

    @BeforeEach
    fun restoreDelivery() { delivery.resetFailure() }

    @Test
    fun smtpRejectionPreservesTheOldTokenAndDoesNotDiscloseTheAccount() {
        val original = pendingAccount()
        afterCooldown()
        delivery.failNext()
        val failed = browser.resend(account.email)
        val unknown = browser.resend("unknown-${account.email}")
        accepted(failed)
        accepted(unknown)
        assertThat(failed.body()).isEqualTo(unknown.body())
        assertThat(mailbox.getMailsSentTo(account.email)).hasSize(1)
        account.verify(original).then().statusCode(200)
        account.login().then().statusCode(200)
    }

    @Test
    fun rejectedDeliveryCanBeRetriedWithoutAnotherCooldownOrPasswordChange() {
        val original = pendingAccount()
        afterCooldown()
        delivery.failNext()
        accepted(browser.resend(account.email))
        accepted(browser.resend(account.email))
        assertThat(mailbox.getMailsSentTo(account.email)).hasSize(2)
        account.verify(original).then().statusCode(400)
        account.verify(latestToken()).then().statusCode(200)
        account.login().then().statusCode(200)
    }
}
