package org.ichderbuchhalter.auth.application

import jakarta.enterprise.context.ApplicationScoped
import org.eclipse.microprofile.config.inject.ConfigProperty
import org.ichderbuchhalter.auth.mail.VerificationEmails
import org.jboss.logging.Logger
import java.time.Clock
import java.time.Duration

sealed interface ResendOutcome {
    data object Accepted : ResendOutcome
    data object InvalidEmail : ResendOutcome
    data class Limited(val retryAfter: Duration) : ResendOutcome
}

@ApplicationScoped
class ResendConfirmationService(
    private val accounts: Accounts,
    private val tokens: VerificationTokens,
    private val emails: VerificationEmails,
    private val limiter: ConfirmationResendLimiter,
    private val clock: Clock,
    @ConfigProperty(name = "app.auth.verification-ttl") private val verificationTtl: Duration,
    @ConfigProperty(name = "app.auth.resend-cooldown") private val cooldown: Duration,
) {
    private val log = Logger.getLogger(ResendConfirmationService::class.java)

    fun resend(email: String, sourceIp: String, language: String): ResendOutcome {
        val normalized = EmailAddress.parse(email) ?: return ResendOutcome.InvalidEmail
        limiter.reserve(normalized, sourceIp)?.let { return ResendOutcome.Limited(it) }
        val now = clock.instant()
        val token = tokens.create()
        val replacement = ConfirmationReplacement(
            normalized, tokens.hash(token), now.plus(verificationTtl), now, now.minus(cooldown),
        )
        try {
            accounts.replaceConfirmation(replacement) { deliver(normalized, token, language) }
        } catch (_: DeliveryRejected) {
            log.warn("Confirmation resend rejected by mail delivery; previous token retained")
        }
        return ResendOutcome.Accepted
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
