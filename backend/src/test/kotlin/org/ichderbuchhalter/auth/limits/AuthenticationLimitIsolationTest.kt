package org.ichderbuchhalter.auth.limits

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
@TestProfile(AuthenticationLimitsProfile::class)
class AuthenticationLimitIsolationTest : AuthenticationLimitsSupport() {
    @Test
    fun exhaustingRegistrationDoesNotPreventSigningInToAnExistingAccount() {
        prepareAccount()
        repeat(3) { assertThat(register().statusCode()).isEqualTo(202) }
        limited(register(), 60)
        assertSignedIn(credential(login(password = account.password)))
    }

    @Test
    fun exhaustingLoginDoesNotPreventRegisteringTheSameEmail() {
        repeat(4) { assertThat(login().statusCode()).isEqualTo(401) }
        limited(login(), 120)
        assertThat(register().statusCode()).isEqualTo(202)
        assertThat(mailbox.getMailsSentTo(account.email)).hasSize(1)
        account.verify().then().statusCode(200)
    }

    @ParameterizedTest
    @ValueSource(strings = ["/auth/resend-verification", "/auth/forgot-password"])
    fun emailDeliveryQuotasDoNotConsumeRegistrationOrLoginSlots(path: String) {
        repeat(20) {
            assertThat(browser.post(path, mapOf("email" to "$it-${account.email}")).statusCode()).isEqualTo(202)
        }
        assertThat(register().statusCode()).isEqualTo(202)
        repeat(4) { assertThat(login().statusCode()).isEqualTo(401) }
        limited(login(), 120)
    }

    @ParameterizedTest
    @ValueSource(strings = ["/auth/resend-verification", "/auth/forgot-password"])
    fun registrationAndLoginQuotasDoNotConsumeEmailDeliverySlots(path: String) {
        repeat(5) { assertThat(register("$it-${account.email}").statusCode()).isEqualTo(202) }
        repeat(7) { assertThat(login("$it-${account.email}").statusCode()).isEqualTo(401) }
        limited(register(), 60)
        limited(login(), 120)
        assertThat(browser.post(path, mapOf("email" to account.email)).statusCode()).isEqualTo(202)
        assertThat(mailbox.getMailsSentTo(account.email)).isEmpty()
    }

    @ParameterizedTest
    @ValueSource(strings = ["/auth/register", "/j_security_check"])
    fun rejectedCrossOriginRequestsDoNotConsumeAuthenticationSlots(path: String) {
        repeat(10) {
            val response = if (path == "/auth/register") register(origin = "https://unrelated.example")
                else login(origin = "https://unrelated.example")
            assertThat(response.statusCode()).isEqualTo(403)
        }
        if (path == "/auth/register") {
            repeat(3) { assertThat(register().statusCode()).isEqualTo(202) }
            limited(register(), 60)
        } else {
            repeat(4) { assertThat(login().statusCode()).isEqualTo(401) }
            limited(login(), 120)
        }
    }
}
