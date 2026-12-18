package org.ichderbuchhalter.auth.mail

import io.quarkus.mailer.Mail
import io.quarkus.mailer.Mailer
import jakarta.enterprise.context.ApplicationScoped
import org.eclipse.microprofile.config.inject.ConfigProperty
import org.ichderbuchhalter.auth.localization.AuthCopy

@ApplicationScoped
class PasswordRecoveryEmails(
    private val mailer: Mailer,
    @ConfigProperty(name = "app.auth.public-base-url") private val publicBaseUrl: String,
) {
    fun send(email: String, token: String, language: String) {
        val copy = AuthCopy.forLanguage(language)
        val link = "${publicBaseUrl.trimEnd('/')}/auth/reset-password?token=$token&language=${copy.language}"
        mailer.send(Mail.withText(email, copy.recoveryTitle, "${copy.recoveryMail}\n\n$link\n\n${copy.ignoreRecoveryMail}"))
    }
}
