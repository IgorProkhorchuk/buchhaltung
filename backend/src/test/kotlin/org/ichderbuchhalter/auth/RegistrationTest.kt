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
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.util.concurrent.Callable
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

@QuarkusTest
@QuarkusTestResource(SqliteTestResource::class, restrictToAnnotatedClass = true)
@TestProfile(AuthenticationProfile::class)
class RegistrationTest {
    @Inject
    lateinit var mailbox: MockMailbox
    private lateinit var client: AuthenticationRequests

    @BeforeEach
    fun prepareIndependentRegistration() {
        mailbox.clear()
        client = AuthenticationRequests(mailbox)
    }

    @Test
    fun registrationSendsOneConfirmationWithoutCreatingAnAuthenticatedSession() {
        val response = client.register()
        response.then().statusCode(202)
        assertThat(response.cookies).doesNotContainKey("quarkus-credential")
        assertThat(response.body.asString()).doesNotContain(client.password)
        val link = client.verificationLink()
        assertThat(link.scheme).isEqualTo("http")
        assertThat(link.host).isEqualTo("localhost")
        assertThat(link.port).isEqualTo(8081)
        assertThat(client.token(link)).hasSizeGreaterThanOrEqualTo(32)
        client.login().then().statusCode(401)
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "not-an-email", "missing@", "@example.test", "a\r\nb@example.test"])
    fun malformedEmailIsRejectedWithoutSendingMail(address: String) {
        client.register(address = address).then().statusCode(400)
        assertThat(mailbox.totalMessagesSent).isZero()
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "short", "12345678901234"])
    fun passwordsShorterThanFifteenCharactersAreRejected(secret: String) {
        client.register(secret = secret).then().statusCode(400)
        assertThat(mailbox.totalMessagesSent).isZero()
    }

    @Test
    fun passwordsBeyondTheBcryptByteLimitAreRejectedRatherThanTruncated() {
        client.register(secret = "я".repeat(37)).then().statusCode(400)
        assertThat(mailbox.totalMessagesSent).isZero()
    }

    @Test
    fun duplicateVerifiedEmailDoesNotReplacePasswordOrDiscloseAccountExistence() {
        val first = client.register()
        first.then().statusCode(202)
        client.verify().then().statusCode(200)
        mailbox.clear()
        val duplicate = client.register(secret = "A different long password!")
        duplicate.then().statusCode(202)
        assertThat(duplicate.body.asString()).isEqualTo(first.body.asString())
        assertThat(mailbox.totalMessagesSent).isZero()
        client.login().then().statusCode(200)
        client.login(secret = "A different long password!").then().statusCode(401)
    }

    @Test
    fun immediateDuplicatePendingRegistrationDoesNotFloodTheMailboxOrReplaceCredentials() {
        client.register().then().statusCode(202)
        val originalToken = client.token()
        client.register(secret = "An attacker replacement password!").then().statusCode(202)
        assertThat(mailbox.getMailsSentTo(client.email)).hasSize(1)
        client.verify(originalToken).then().statusCode(200)
        client.login().then().statusCode(200)
    }

    @Test
    fun crossOriginRegistrationIsRejectedWithoutSendingMail() {
        client.request("https://unrelated.example")
            .formParam("email", client.email).formParam("password", client.password)
            .post("/auth/register").then().statusCode(403)
        assertThat(mailbox.totalMessagesSent).isZero()
    }

    @Test
    fun forgedHostCannotChangeTheConfirmationLinkDestination() {
        client.request().header("X-Forwarded-Host", "attacker.example")
            .formParam("email", client.email).formParam("password", client.password)
            .formParam("language", "uk").post("/auth/register").then().statusCode(202)
        assertThat(client.verificationLink().host).isEqualTo("localhost")
    }

    @Test
    fun emailWhitespaceAndCaseDoNotCreateAnotherAccount() {
        client.activate()
        mailbox.clear()
        client.register(address = "  ${client.email.uppercase()}  ", secret = "A different long password!")
            .then().statusCode(202)
        assertThat(mailbox.totalMessagesSent).isZero()
        client.login().then().statusCode(200)
        client.login(address = client.email.uppercase()).then().statusCode(200)
    }

    @Test
    fun simultaneousRegistrationsCreateOneAccountAndOneConfirmationEmail() {
        val barrier = CyclicBarrier(2)
        Executors.newFixedThreadPool(2).use { executor ->
            val attempts = List(2) {
                executor.submit(Callable {
                    barrier.await(10, TimeUnit.SECONDS)
                    client.register().statusCode
                })
            }
            assertThat(attempts.map { it.get(20, TimeUnit.SECONDS) }).containsExactly(202, 202)
        }
        assertThat(mailbox.getMailsSentTo(client.email)).hasSize(1)
        client.verify().then().statusCode(200)
        client.login().then().statusCode(200)
    }
}
