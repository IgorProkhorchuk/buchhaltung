package org.ichderbuchhalter.auth.recovery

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
@TestProfile(PasswordRecoveryDeliveryFailureProfile::class)
class PasswordRecoveryDeliveryFailureTest : PasswordRecoverySupport() {
    @Inject
    lateinit var delivery: FailingRecoveryMailer

    @BeforeEach
    fun restoreDelivery() { delivery.resetFailure() }

    @Test
    fun rejectedDeliveryPreservesCredentialsSessionsAndAnAlreadyDeliveredToken() {
        confirmedAccount()
        val cookies = credential()
        val original = issueReset()
        afterCooldown()
        delivery.failNext()
        val failed = recover()
        val unknown = recover("unknown-${account.email}")
        accepted(failed)
        accepted(unknown)
        assertThat(failed.body()).isEqualTo(unknown.body())
        assertThat(mailbox.getMailsSentTo(account.email)).hasSize(1)
        identity(cookies).then().statusCode(200)
        account.login().then().statusCode(200)
        reset(original).then().statusCode(200)
    }

    @Test
    fun rejectedFirstDeliveryDoesNotDeleteTheAccountAndCanBeRetriedImmediately() {
        confirmedAccount()
        val cookies = credential()
        delivery.failNext()
        accepted(recover())
        assertThat(mailbox.totalMessagesSent).isZero()
        identity(cookies).then().statusCode(200)
        account.login().then().statusCode(200)
        accepted(recover())
        assertThat(mailbox.getMailsSentTo(account.email)).hasSize(1)
        reset(resetToken()).then().statusCode(200)
        identity(cookies).then().statusCode(401)
        account.login(secret = newPassword).then().statusCode(200)
    }

    @Test
    fun failedDeliveryStillConsumesARequestQuotaSlot() {
        confirmedAccount()
        repeat(5) {
            delivery.failNext()
            accepted(recover())
        }
        val blocked = recover()
        assertThat(blocked.statusCode()).isEqualTo(429)
        assertThat(blocked.headers().firstValue("Retry-After").orElse("")).isEqualTo("3600")
        assertThat(mailbox.totalMessagesSent).isZero()
        account.login().then().statusCode(200)
    }
}
