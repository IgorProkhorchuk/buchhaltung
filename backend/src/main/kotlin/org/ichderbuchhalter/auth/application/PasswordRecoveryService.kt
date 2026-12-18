package org.ichderbuchhalter.auth.application

import jakarta.enterprise.context.ApplicationScoped
import org.eclipse.microprofile.config.inject.ConfigProperty
import org.ichderbuchhalter.auth.mail.PasswordRecoveryEmails
import org.jboss.logging.Logger
import java.time.Clock
import java.time.Duration

@ApplicationScoped
class PasswordRecoveryService(
    private val accounts: Accounts,
    private val tokens: VerificationTokens,
    private val emails: PasswordRecoveryEmails,
    private val limiter: PasswordRecoveryLimiter,
    private val clock: Clock,
    @ConfigProperty(name = "app.auth.password-reset-ttl") private val ttl: Duration,
    @ConfigProperty(name = "app.auth.password-reset-cooldown") private val cooldown: Duration,
) {
    private val log = Logger.getLogger(PasswordRecoveryService::class.java)

    fun request(email: String, sourceIp: String, language: String): EmailRequestOutcome {
        val normalized = EmailAddress.parse(email) ?: return EmailRequestOutcome.InvalidEmail
        limiter.reserve(normalized, sourceIp)?.let { return EmailRequestOutcome.Limited(it) }
        val now = clock.instant()
        val token = tokens.create()
        val replacement = PasswordResetReplacement(
            normalized, tokens.hash(token), now.plus(ttl), now, now.minus(cooldown),
        )
        try {
            accounts.replacePasswordReset(replacement) { deliver(normalized, token, language) }
        } catch (_: DeliveryRejected) {
            log.warn("Password recovery delivery failed; previous token and credentials retained")
        }
        return EmailRequestOutcome.Accepted
    }

    private fun deliver(email: String, token: String, language: String) {
        try {
            emails.send(email, token, language)
        } catch (failure: RuntimeException) {
            throw DeliveryRejected(failure)
        }
    }

    private class DeliveryRejected(cause: RuntimeException) : RuntimeException(cause)
}
