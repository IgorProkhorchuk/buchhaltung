package org.ichderbuchhalter.auth.persistence

import jakarta.enterprise.context.ApplicationScoped
import org.ichderbuchhalter.auth.application.Accounts
import org.ichderbuchhalter.auth.application.PendingAccount
import java.time.Instant
import javax.sql.DataSource

@ApplicationScoped
class SqliteAccounts(private val datasource: DataSource) : Accounts {
    override fun createPending(account: PendingAccount): Boolean = datasource.connection.use { connection ->
        connection.prepareStatement(
            """INSERT INTO accounts (id, email, password_hash, verification_hash, verification_expires_at)
                VALUES (?, ?, ?, ?, ?) ON CONFLICT(email) DO NOTHING""",
        ).use { statement ->
            statement.setString(1, account.id)
            statement.setString(2, account.email)
            statement.setString(3, account.passwordHash)
            statement.setString(4, account.verificationHash)
            statement.setLong(5, account.expiresAt.toEpochMilli())
            statement.executeUpdate() == 1
        }
    }

    override fun confirm(verificationHash: String, now: Instant): Boolean = datasource.connection.use { connection ->
        connection.prepareStatement(
            """UPDATE accounts SET verified_at=?, verification_hash=NULL, verification_expires_at=NULL
                WHERE verification_hash=? AND verification_expires_at>? AND verified_at IS NULL""",
        ).use { statement ->
            statement.setLong(1, now.toEpochMilli())
            statement.setString(2, verificationHash)
            statement.setLong(3, now.toEpochMilli())
            statement.executeUpdate() == 1
        }
    }

    override fun removePending(id: String) {
        datasource.connection.use { connection ->
            connection.prepareStatement("DELETE FROM accounts WHERE id=? AND verified_at IS NULL").use { statement ->
                statement.setString(1, id)
                statement.executeUpdate()
            }
        }
    }
}
