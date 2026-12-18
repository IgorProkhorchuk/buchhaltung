package org.ichderbuchhalter.auth.persistence

import org.jetbrains.exposed.v1.core.Table

internal object AccountsTable : Table("accounts") {
    val id = text("id")
    val email = text("email").uniqueIndex()
    val passwordHash = text("password_hash")
    val verifiedAt = long("verified_at").nullable()
    val verificationHash = text("verification_hash").nullable().uniqueIndex()
    val verificationExpiresAt = long("verification_expires_at").nullable()
    val verificationSentAt = long("verification_sent_at").nullable()

    override val primaryKey = PrimaryKey(id)
}
