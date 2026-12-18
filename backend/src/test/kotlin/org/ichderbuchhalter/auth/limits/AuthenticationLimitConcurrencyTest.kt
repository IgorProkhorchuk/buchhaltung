package org.ichderbuchhalter.auth.limits

import io.quarkus.test.common.QuarkusTestResource
import io.quarkus.test.junit.QuarkusTest
import io.quarkus.test.junit.TestProfile
import jakarta.inject.Inject
import org.assertj.core.api.Assertions.assertThat
import org.ichderbuchhalter.auth.AuthenticationBrowser
import org.ichderbuchhalter.storage.SqliteTestResource
import org.junit.jupiter.api.Test

@QuarkusTest
@QuarkusTestResource(SqliteTestResource::class, restrictToAnnotatedClass = true)
@TestProfile(AuthenticationLimitsProfile::class)
class AuthenticationLimitConcurrencyTest : AuthenticationLimitsSupport() {
    @Inject lateinit var passwords: ObservedPasswordRequests

    @Test
    fun concurrentRegistrationsFromDifferentIpsCannotExceedTheEmailBudget() {
        repeat(2) { assertThat(register().statusCode()).isEqualTo(202) }
        AuthenticationBrowser().use { other ->
            val statuses = together(listOf({ register().statusCode() }, { register(client = other).statusCode() }))
            assertThat(statuses).containsExactlyInAnyOrder(202, 429)
        }
        assertThat(mailbox.getMailsSentTo(account.email)).hasSize(1)
        account.verify().then().statusCode(200)
    }

    @Test
    fun concurrentRegistrationsCannotExceedTheIpBudgetOrCreateTheRejectedAccount() {
        repeat(4) { assertThat(register("$it-${account.email}").statusCode()).isEqualTo(202) }
        val addresses = listOf("last-0-${account.email}", "last-1-${account.email}")
        val statuses = together(addresses.map { email -> { register(email).statusCode() } })
        assertThat(statuses).containsExactlyInAnyOrder(202, 429)
        val accepted = addresses[statuses.indexOf(202)]
        val blocked = addresses[statuses.indexOf(429)]
        assertThat(mailbox.getMailsSentTo(accepted)).hasSize(1)
        assertThat(mailbox.getMailsSentTo(blocked)).isEmpty()
        advanceSeconds(60)
        assertThat(register(blocked).statusCode()).isEqualTo(202)
        assertThat(mailbox.getMailsSentTo(blocked)).hasSize(1)
    }

    @Test
    fun concurrentLoginsFromDifferentIpsCannotExceedTheEmailBudget() {
        repeat(3) { assertThat(login().statusCode()).isEqualTo(401) }
        AuthenticationBrowser().use { other ->
            val statuses = together(listOf({ login().statusCode() }, { login(client = other).statusCode() }))
            assertThat(statuses).containsExactlyInAnyOrder(401, 429)
        }
        assertThat(passwords.count(account.email)).isEqualTo(4)
    }

    @Test
    fun concurrentLoginsCannotExceedTheIpBudgetOrVerifyAnExtraPassword() {
        repeat(6) { assertThat(login("$it-${account.email}").statusCode()).isEqualTo(401) }
        val addresses = listOf("last-0-${account.email}", "last-1-${account.email}")
        val statuses = together(addresses.map { email -> { login(email).statusCode() } })
        assertThat(statuses).containsExactlyInAnyOrder(401, 429)
        assertThat(addresses.sumOf(passwords::count)).isEqualTo(1)
    }
}
