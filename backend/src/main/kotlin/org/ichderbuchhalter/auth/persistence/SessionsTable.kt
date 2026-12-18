package org.ichderbuchhalter.auth.persistence

import org.jetbrains.exposed.v1.core.Table

internal object SessionsTable : Table("account_sessions") {
    val tokenHash = text("token_hash")
    // Keep the original value when a password reset replaces the account's subject.
    val subject = text("subject")
    val idleExpiresAt = long("idle_expires_at")
    val expiresAt = long("expires_at")

    override val primaryKey = PrimaryKey(tokenHash)
}
