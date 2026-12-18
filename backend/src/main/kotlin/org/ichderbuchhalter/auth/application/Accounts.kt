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

interface Accounts {
    fun createPending(account: PendingAccount): Boolean
    fun confirm(verificationHash: String, now: Instant): Boolean
    fun removePending(id: String)

    /** Serialize with confirmation and other replacements; roll back the replacement if delivery throws. */
    fun replaceConfirmation(replacement: ConfirmationReplacement, deliver: () -> Unit)
}
