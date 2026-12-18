package org.ichderbuchhalter.auth.limits

import io.quarkus.test.common.QuarkusTestResource
import io.quarkus.test.junit.QuarkusTest
import io.quarkus.test.junit.TestProfile
import jakarta.inject.Inject
import org.assertj.core.api.Assertions.assertThat
import org.ichderbuchhalter.auth.resend.FailingVerificationEmails
import org.ichderbuchhalter.storage.SqliteTestResource
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@QuarkusTest
@QuarkusTestResource(SqliteTestResource::class, restrictToAnnotatedClass = true)
@TestProfile(RegistrationLimitsDeliveryProfile::class)
class RegistrationLimitDeliveryFailureTest : AuthenticationLimitsSupport() {
    @Inject lateinit var delivery: FailingVerificationEmails

    @BeforeEach
    fun restoreDelivery() { delivery.resetFailure() }

    @Test
    fun smtpRejectionsConsumeRegistrationSlotsWithoutCreatingAnAccount() {
        repeat(3) {
            delivery.failNext()
            assertThat(register().statusCode()).isEqualTo(503)
        }
        limited(register(), 60)
        assertThat(mailbox.getMailsSentTo(account.email)).isEmpty()
        advanceSeconds(60)
        assertThat(register().statusCode()).isEqualTo(202)
        assertThat(mailbox.getMailsSentTo(account.email)).hasSize(1)
        account.verify().then().statusCode(200)
        assertSignedIn(credential(login(password = account.password)))
    }
}
