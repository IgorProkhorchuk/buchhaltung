package org.ichderbuchhalter.auth.application

import java.time.Instant

data class PendingAccount(
    val id: String,
    val email: String,
    val passwordHash: String,
    val verificationHash: String,
    val expiresAt: Instant,
)

interface Accounts {
    fun createPending(account: PendingAccount): Boolean
    fun confirm(verificationHash: String, now: Instant): Boolean
    fun removePending(id: String)
}
