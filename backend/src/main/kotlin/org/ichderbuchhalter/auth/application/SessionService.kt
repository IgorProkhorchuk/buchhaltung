package org.ichderbuchhalter.auth.application

import jakarta.enterprise.context.ApplicationScoped
import org.eclipse.microprofile.config.inject.ConfigProperty
import java.time.Clock
import java.time.Duration

@ApplicationScoped
class SessionService(
    private val sessions: Sessions,
    private val tokens: VerificationTokens,
    private val clock: Clock,
    @ConfigProperty(name = "app.auth.session-idle-timeout") private val idleTimeout: Duration,
    @ConfigProperty(name = "app.auth.session-absolute-timeout") private val absoluteTimeout: Duration,
) {
    init {
        require(!idleTimeout.isNegative && !idleTimeout.isZero) { "Session idle timeout must be positive" }
        require(!absoluteTimeout.isNegative && !absoluteTimeout.isZero) { "Session absolute timeout must be positive" }
    }

    fun create(subject: String, previousToken: String?): String? {
        val token = tokens.create()
        val now = clock.instant()
        val session = NewSession(tokens.hash(token), subject, previousToken?.let(tokens::hash), now,
            now.plus(idleTimeout), now.plus(absoluteTimeout))
        return token.takeIf { sessions.create(session) }
    }

    fun authenticate(token: String): SessionAccount? {
        val now = clock.instant()
        return sessions.authenticate(tokens.hash(token), now, now.plus(idleTimeout))
    }

    fun revoke(token: String) = sessions.revoke(tokens.hash(token))

    fun revokeAll(subject: String) = sessions.revokeAll(subject)
}
