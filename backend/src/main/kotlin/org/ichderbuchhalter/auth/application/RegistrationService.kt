package org.ichderbuchhalter.auth.application

import io.quarkus.elytron.security.common.BcryptUtil
import jakarta.enterprise.context.ApplicationScoped
import org.eclipse.microprofile.config.inject.ConfigProperty
import org.ichderbuchhalter.auth.mail.VerificationEmails
import java.time.Clock
import java.time.Duration
import java.util.UUID

enum class RegistrationOutcome { ACCEPTED, INVALID_INPUT, MAIL_UNAVAILABLE }

@ApplicationScoped
class RegistrationService(
    private val accounts: Accounts,
    private val tokens: VerificationTokens,
    private val emails: VerificationEmails,
    private val clock: Clock,
    @ConfigProperty(name = "app.auth.verification-ttl") private val verificationTtl: Duration,
) {
    fun register(email: String, password: String, language: String): RegistrationOutcome {
        val normalized = EmailAddress.parse(email) ?: return RegistrationOutcome.INVALID_INPUT
        if (!validPassword(password)) return RegistrationOutcome.INVALID_INPUT
        val token = tokens.create()
        val now = clock.instant()
        val account = PendingAccount(
            UUID.randomUUID().toString(), normalized, BcryptUtil.bcryptHash(password.toCharArray()),
            tokens.hash(token), now.plus(verificationTtl), now,
        )
        if (!accounts.createPending(account)) return RegistrationOutcome.ACCEPTED
        return deliverConfirmation(account, token, language)
    }

    fun confirm(token: String): Boolean = token.isNotBlank() && accounts.confirm(tokens.hash(token), clock.instant())

    private fun deliverConfirmation(account: PendingAccount, token: String, language: String): RegistrationOutcome {
        try {
            emails.send(account.email, token, language)
        } catch (_: RuntimeException) {
            // Allow registration to be retried after SMTP failure; do not remove an already confirmed account.
            accounts.removePending(account.id)
            return RegistrationOutcome.MAIL_UNAVAILABLE
        }
        return RegistrationOutcome.ACCEPTED
    }

    private fun validPassword(password: String): Boolean =
        password.codePointCount(0, password.length) >= 15 && password.toByteArray(Charsets.UTF_8).size <= 72 &&
            '\u0000' !in password
}
