package org.ichderbuchhalter.auth

import io.quarkus.mailer.MockMailbox
import io.quarkus.test.common.QuarkusTestResource
import io.quarkus.test.junit.QuarkusTest
import org.ichderbuchhalter.storage.SqliteTestResource
import io.quarkus.test.junit.TestProfile
import jakarta.inject.Inject
import org.junit.jupiter.api.Test

@QuarkusTest
@QuarkusTestResource(SqliteTestResource::class, restrictToAnnotatedClass = true)
@TestProfile(ExpiredVerificationProfile::class)
class ExpiredEmailVerificationTest {
    @Inject
    lateinit var mailbox: MockMailbox

    @Test
    fun expiredTokenCannotActivateAccount() {
        val client = AuthenticationRequests(mailbox)
        client.register().then().statusCode(202)
        client.verify().then().statusCode(400)
        client.login().then().statusCode(401)
    }
}
