package org.ichderbuchhalter.auth

import io.quarkus.mailer.MockMailbox
import io.quarkus.test.common.QuarkusTestResource
import io.quarkus.test.junit.QuarkusTest
import org.ichderbuchhalter.storage.SqliteTestResource
import io.quarkus.test.junit.TestProfile
import jakarta.inject.Inject
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.util.concurrent.Callable
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

@QuarkusTest
@QuarkusTestResource(SqliteTestResource::class, restrictToAnnotatedClass = true)
@TestProfile(AuthenticationProfile::class)
class EmailVerificationTest {
    @Inject
    lateinit var mailbox: MockMailbox
    private lateinit var client: AuthenticationRequests

    @BeforeEach
    fun prepareIndependentAccount() {
        mailbox.clear()
        client = AuthenticationRequests(mailbox)
    }

    @Test
    fun openingConfirmationLinkShowsAPageWithoutActivatingAccountOrConsumingToken() {
        client.register().then().statusCode(202)
        client.request().get(client.verificationLink()).then().statusCode(200).contentType("text/html")
        client.login().then().statusCode(401)
        client.verify().then().statusCode(200)
        client.login().then().statusCode(200)
    }

    @Test
    fun confirmationEnablesLoginWithoutAutomaticallyLoggingTheBrowserIn() {
        client.register().then().statusCode(202)
        val response = client.verify()
        response.then().statusCode(200)
        assertThat(response.cookies).doesNotContainKey("quarkus-credential")
        client.login().then().statusCode(200)
    }

    @Test
    fun consumedTokenCannotBeUsedAgain() {
        client.register().then().statusCode(202)
        val token = client.token()
        client.verify(token).then().statusCode(200)
        client.verify(token).then().statusCode(400)
        client.login().then().statusCode(200)
    }

    @Test
    fun invalidTokenCannotActivatePendingAccount() {
        client.register().then().statusCode(202)
        client.verify("invalid-token").then().statusCode(400)
        client.login().then().statusCode(401)
        client.verify().then().statusCode(200)
    }

    @Test
    fun simultaneousConfirmationConsumesTokenExactlyOnce() {
        client.register().then().statusCode(202)
        val token = client.token()
        val barrier = CyclicBarrier(2)
        Executors.newFixedThreadPool(2).use { executor ->
            val attempts = List(2) {
                executor.submit(Callable {
                    barrier.await(10, TimeUnit.SECONDS)
                    client.verify(token).statusCode
                })
            }
            assertThat(attempts.map { it.get(20, TimeUnit.SECONDS) }).containsExactlyInAnyOrder(200, 400)
        }
        client.login().then().statusCode(200)
    }

    @Test
    fun crossOriginConfirmationDoesNotConsumeToken() {
        client.register().then().statusCode(202)
        val token = client.token()
        client.request("https://unrelated.example").formParam("token", token)
            .post("/auth/verify").then().statusCode(403)
        client.login().then().statusCode(401)
        client.verify(token).then().statusCode(200)
    }
}
