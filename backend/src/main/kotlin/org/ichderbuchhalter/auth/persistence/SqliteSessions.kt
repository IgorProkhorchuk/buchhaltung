package org.ichderbuchhalter.auth.persistence

import jakarta.annotation.PreDestroy
import jakarta.enterprise.context.ApplicationScoped
import org.ichderbuchhalter.auth.application.NewSession
import org.ichderbuchhalter.auth.application.SessionAccount
import org.ichderbuchhalter.auth.application.Sessions
import org.jetbrains.exposed.v1.core.DatabaseConfig
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.greater
import org.jetbrains.exposed.v1.core.inSubQuery
import org.jetbrains.exposed.v1.core.isNotNull
import org.jetbrains.exposed.v1.core.lessEq
import org.jetbrains.exposed.v1.core.or
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.update
import java.sql.Connection
import java.time.Instant
import javax.sql.DataSource

@ApplicationScoped
class SqliteSessions(datasource: DataSource) : Sessions {
    private val database = Database.connect(datasource, databaseConfig = DatabaseConfig {
        defaultIsolationLevel = Connection.TRANSACTION_SERIALIZABLE
    })

    override fun create(session: NewSession): Boolean = transaction(database) {
        // Acquire SQLite's write lock before reading: serialize with logout and password reset.
        SessionsTable.deleteWhere {
            (expiresAt lessEq session.now.toEpochMilli()) or (idleExpiresAt lessEq session.now.toEpochMilli())
        }
        val confirmed = AccountsTable.select(AccountsTable.sessionSubject).where {
            (AccountsTable.sessionSubject eq session.subject) and AccountsTable.verifiedAt.isNotNull()
        }.any()
        if (!confirmed) return@transaction false
        session.previousHash?.let { previous ->
            SessionsTable.deleteWhere { tokenHash eq previous }
        }
        SessionsTable.insert {
            it[tokenHash] = session.tokenHash
            it[subject] = session.subject
            it[idleExpiresAt] = session.idleExpiresAt.toEpochMilli()
            it[expiresAt] = session.expiresAt.toEpochMilli()
        }
        true
    }

    override fun authenticate(tokenHash: String, now: Instant, idleExpiresAt: Instant): SessionAccount? =
        transaction(database) {
            val updated = SessionsTable.update({
                (SessionsTable.tokenHash eq tokenHash) and
                    (SessionsTable.idleExpiresAt greater now.toEpochMilli()) and
                    (SessionsTable.expiresAt greater now.toEpochMilli()) and
                    (SessionsTable.subject inSubQuery AccountsTable.select(AccountsTable.sessionSubject)
                        .where { AccountsTable.verifiedAt.isNotNull() })
            }) {
                it[SessionsTable.idleExpiresAt] = idleExpiresAt.toEpochMilli()
            }
            if (updated != 1) return@transaction null
            SessionsTable.join(AccountsTable, JoinType.INNER, SessionsTable.subject, AccountsTable.sessionSubject)
                .select(AccountsTable.sessionSubject, AccountsTable.email)
                .where { SessionsTable.tokenHash eq tokenHash }
                .single().let { SessionAccount(it[AccountsTable.sessionSubject], it[AccountsTable.email]) }
        }

    override fun revoke(tokenHash: String) {
        transaction(database) { SessionsTable.deleteWhere { SessionsTable.tokenHash eq tokenHash } }
    }

    override fun revokeAll(subject: String) {
        transaction(database) { SessionsTable.deleteWhere { SessionsTable.subject eq subject } }
    }

    @PreDestroy
    fun unregisterDatabase() {
        TransactionManager.closeAndUnregister(database)
    }
}
