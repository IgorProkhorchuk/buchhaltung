package org.ichderbuchhalter.auth.application

import java.time.Instant

data class PendingAccount(
    val id: String,
    val email: String,
    val passwordHash: String,
    val verificationHash: String,
    val expiresAt: Instant,
    val sentAt: Instant,
)

data class ConfirmationReplacement(
    val email: String,
    val verificationHash: String,
    val expiresAt: Instant,
    val sentAt: Instant,
    val previousSendDeadline: Instant,
)

data class PasswordResetReplacement(
    val email: String,
    val tokenHash: String,
    val expiresAt: Instant,
    val sentAt: Instant,
    val previousSendDeadline: Instant,
)

data class SessionAccount(val subject: String, val email: String)

interface Accounts {
    fun createPending(account: PendingAccount): Boolean
    fun confirm(verificationHash: String, now: Instant): Boolean
    fun removePending(id: String)

    /** Serialize with confirmation and other replacements; roll back the replacement if delivery throws. */
    fun replaceConfirmation(replacement: ConfirmationReplacement, deliver: () -> Unit)

    /** Replace only for confirmed accounts after the cutoff; delivery failure retains the old token and send time. */
    fun replacePasswordReset(replacement: PasswordResetReplacement, deliver: () -> Unit)
    fun hasPasswordReset(tokenHash: String, now: Instant): Boolean

    /** Consume a valid token, change the password and revoke old cookie subjects in one atomic operation. */
    fun resetPassword(tokenHash: String, passwordHash: String, sessionSubject: String, now: Instant): Boolean
    fun findSession(subject: String): SessionAccount?
}
