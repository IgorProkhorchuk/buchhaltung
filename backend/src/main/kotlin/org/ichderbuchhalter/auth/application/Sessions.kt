package org.ichderbuchhalter.auth.application

import java.time.Instant

data class SessionAccount(val subject: String, val email: String)

data class NewSession(
    val tokenHash: String,
    val subject: String,
    val previousHash: String?,
    val now: Instant,
    val idleExpiresAt: Instant,
    val expiresAt: Instant,
)

interface Sessions {
    /** Check the password snapshot's subject and replace the presented session atomically. */
    fun create(session: NewSession): Boolean

    /** Extend only a live session; never recreate a revoked or expired row. */
    fun authenticate(tokenHash: String, now: Instant, idleExpiresAt: Instant): SessionAccount?
    fun revoke(tokenHash: String)

    /** Revoke every session with this authenticated account subject atomically. */
    fun revokeAll(subject: String)
}
