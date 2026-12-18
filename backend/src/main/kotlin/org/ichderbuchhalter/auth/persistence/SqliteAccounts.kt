package org.ichderbuchhalter.auth.persistence

import jakarta.annotation.PreDestroy
import jakarta.enterprise.context.ApplicationScoped
import org.ichderbuchhalter.auth.application.Accounts
import org.ichderbuchhalter.auth.application.ConfirmationReplacement
import org.ichderbuchhalter.auth.application.PasswordResetReplacement
import org.ichderbuchhalter.auth.application.PendingAccount
import org.ichderbuchhalter.auth.application.SessionAccount
import org.jetbrains.exposed.v1.core.DatabaseConfig
import org.jetbrains.exposed.v1.core.Op
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.greater
import org.jetbrains.exposed.v1.core.isNotNull
import org.jetbrains.exposed.v1.core.isNull
import org.jetbrains.exposed.v1.core.lessEq
import org.jetbrains.exposed.v1.core.or
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.update
import org.jetbrains.exposed.v1.jdbc.upsert
import java.sql.Connection
import java.time.Instant
import java.util.UUID
import javax.sql.DataSource

@ApplicationScoped
class SqliteAccounts(datasource: DataSource) : Accounts {
    private val database = Database.connect(datasource, databaseConfig = DatabaseConfig {
        defaultIsolationLevel = Connection.TRANSACTION_SERIALIZABLE
    })

    override fun createPending(account: PendingAccount): Boolean = transaction(database) {
        // A false update predicate ignores only email conflicts, without suppressing other constraints.
        AccountsTable.upsert(
            AccountsTable.email,
            onUpdate = { it[AccountsTable.email] = AccountsTable.email },
            where = { Op.FALSE },
        ) {
            it[id] = account.id
            it[email] = account.email
            it[passwordHash] = account.passwordHash
            it[verificationHash] = account.verificationHash
            it[verificationExpiresAt] = account.expiresAt.toEpochMilli()
            it[verificationSentAt] = account.sentAt.toEpochMilli()
            it[sessionSubject] = UUID.randomUUID().toString()
        }.insertedCount == 1
    }

    override fun confirm(verificationHash: String, now: Instant): Boolean = transaction(database) {
        AccountsTable.update({
            (AccountsTable.verificationHash eq verificationHash) and
                (AccountsTable.verificationExpiresAt greater now.toEpochMilli()) and AccountsTable.verifiedAt.isNull()
        }) {
            it[verifiedAt] = now.toEpochMilli()
            it[AccountsTable.verificationHash] = null
            it[verificationExpiresAt] = null
        } == 1
    }

    override fun removePending(id: String) {
        transaction(database) {
            AccountsTable.deleteWhere { (AccountsTable.id eq id) and verifiedAt.isNull() }
        }
    }

    override fun replaceConfirmation(replacement: ConfirmationReplacement, deliver: () -> Unit) {
        transaction(database) {
            // Never replay an external delivery if a database operation fails after sending.
            maxAttempts = 1
            val replaced = AccountsTable.update({
                (AccountsTable.email eq replacement.email) and AccountsTable.verifiedAt.isNull() and
                    (AccountsTable.verificationSentAt.isNull() or
                        (AccountsTable.verificationSentAt lessEq replacement.previousSendDeadline.toEpochMilli()))
            }) {
                it[verificationHash] = replacement.verificationHash
                it[verificationExpiresAt] = replacement.expiresAt.toEpochMilli()
                it[verificationSentAt] = replacement.sentAt.toEpochMilli()
            }
            if (replaced == 1) deliver()
        }
    }

    override fun replacePasswordReset(replacement: PasswordResetReplacement, deliver: () -> Unit) {
        transaction(database) {
            maxAttempts = 1
            val replaced = AccountsTable.update({
                (AccountsTable.email eq replacement.email) and AccountsTable.verifiedAt.isNotNull() and
                    (AccountsTable.passwordResetSentAt.isNull() or
                        (AccountsTable.passwordResetSentAt lessEq replacement.previousSendDeadline.toEpochMilli()))
            }) {
                it[passwordResetHash] = replacement.tokenHash
                it[passwordResetExpiresAt] = replacement.expiresAt.toEpochMilli()
                it[passwordResetSentAt] = replacement.sentAt.toEpochMilli()
            }
            if (replaced == 1) deliver()
        }
    }

    override fun hasPasswordReset(tokenHash: String, now: Instant): Boolean = transaction(database) {
        AccountsTable.selectAll().where { validPasswordReset(tokenHash, now) }.limit(1).any()
    }

    override fun resetPassword(
        tokenHash: String, passwordHash: String, sessionSubject: String, now: Instant,
    ): Boolean = transaction(database) {
        AccountsTable.update({ validPasswordReset(tokenHash, now) }) {
            it[AccountsTable.passwordHash] = passwordHash
            it[AccountsTable.sessionSubject] = sessionSubject
            it[passwordResetHash] = null
            it[passwordResetExpiresAt] = null
        } == 1
    }

    private fun validPasswordReset(tokenHash: String, now: Instant) =
        (AccountsTable.passwordResetHash eq tokenHash) and AccountsTable.verifiedAt.isNotNull() and
            (AccountsTable.passwordResetExpiresAt greater now.toEpochMilli())

    override fun findSession(subject: String): SessionAccount? = transaction(database) {
        AccountsTable.selectAll().where {
            (AccountsTable.sessionSubject eq subject) and AccountsTable.verifiedAt.isNotNull()
        }.singleOrNull()?.let { SessionAccount(it[AccountsTable.sessionSubject], it[AccountsTable.email]) }
    }

    @PreDestroy
    fun unregisterDatabase() {
        TransactionManager.closeAndUnregister(database)
    }
}
