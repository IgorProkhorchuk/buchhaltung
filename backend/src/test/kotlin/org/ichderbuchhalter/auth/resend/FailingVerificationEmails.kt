package org.ichderbuchhalter.auth.resend

import io.quarkus.mailer.Mailer
import jakarta.enterprise.inject.Alternative
import jakarta.inject.Singleton
import org.eclipse.microprofile.config.inject.ConfigProperty
import org.ichderbuchhalter.auth.mail.VerificationEmails
import java.util.concurrent.atomic.AtomicBoolean

/** Fail before SMTP accepts a message; enabled only in the delivery-failure profile. */
@Alternative
@Singleton
class FailingVerificationEmails(
    mailer: Mailer,
    @ConfigProperty(name = "app.auth.public-base-url") publicBaseUrl: String,
) : VerificationEmails(mailer, publicBaseUrl) {
    private val failure = AtomicBoolean()

    fun failNext() { failure.set(true) }
    fun resetFailure() { failure.set(false) }

    override fun send(email: String, token: String, language: String) {
        if (failure.compareAndSet(true, false)) throw IllegalStateException("SMTP rejected the message before acceptance")
        super.send(email, token, language)
    }
}
