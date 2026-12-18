package org.ichderbuchhalter.auth.application

import io.quarkus.elytron.security.common.BcryptUtil
import jakarta.enterprise.context.ApplicationScoped
import java.time.Clock
import java.util.UUID

enum class PasswordResetOutcome { CHANGED, INVALID_TOKEN, INVALID_PASSWORD }

@ApplicationScoped
class PasswordResetService(
    private val accounts: Accounts,
    private val tokens: VerificationTokens,
    private val clock: Clock,
) {
    fun reset(token: String, password: String): PasswordResetOutcome {
        if (!Passwords.valid(password)) return PasswordResetOutcome.INVALID_PASSWORD
        if (token.isBlank()) return PasswordResetOutcome.INVALID_TOKEN
        val hash = tokens.hash(token)
        // Avoid BCrypt work for unknown/expired tokens; the final update checks the token again atomically.
        if (!accounts.hasPasswordReset(hash, clock.instant())) return PasswordResetOutcome.INVALID_TOKEN
        val passwordHash = BcryptUtil.bcryptHash(password.toCharArray())
        return if (accounts.resetPassword(hash, passwordHash, UUID.randomUUID().toString(), clock.instant())) {
            PasswordResetOutcome.CHANGED
        } else PasswordResetOutcome.INVALID_TOKEN
    }
}
