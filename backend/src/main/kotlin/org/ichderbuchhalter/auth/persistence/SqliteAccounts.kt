package org.ichderbuchhalter.auth.persistence

import jakarta.annotation.PreDestroy
import jakarta.enterprise.context.ApplicationScoped
import org.ichderbuchhalter.auth.application.Accounts
import org.ichderbuchhalter.auth.application.PendingAccount
import org.jetbrains.exposed.v1.core.DatabaseConfig
import org.jetbrains.exposed.v1.core.Op
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.greater
import org.jetbrains.exposed.v1.core.isNull
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.update
import org.jetbrains.exposed.v1.jdbc.upsert
import java.sql.Connection
import java.time.Instant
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

    @PreDestroy
    fun unregisterDatabase() {
        TransactionManager.closeAndUnregister(database)
    }
}
