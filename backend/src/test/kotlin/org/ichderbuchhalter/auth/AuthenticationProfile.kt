package org.ichderbuchhalter.auth

import io.quarkus.test.junit.QuarkusTestProfile
import org.ichderbuchhalter.storage.SqliteCompatibilityProfile

open class AuthenticationProfile : QuarkusTestProfile {
    override fun getConfigOverrides(): Map<String, String> = SqliteCompatibilityProfile().getConfigOverrides() + mapOf(
        "quarkus.flyway.locations" to "db/migration",
        "quarkus.mailer.mock" to "true",
        "app.auth.public-base-url" to "http://localhost:8081",
        "app.auth.verification-ttl" to "24h",
    )
}

class ExpiredVerificationProfile : AuthenticationProfile() {
    override fun getConfigOverrides(): Map<String, String> =
        super.getConfigOverrides() + ("app.auth.verification-ttl" to "0s")
}
