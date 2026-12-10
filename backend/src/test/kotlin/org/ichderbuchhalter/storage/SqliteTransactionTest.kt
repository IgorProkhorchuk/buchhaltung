package org.ichderbuchhalter.storage

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import java.sql.SQLException

class SqliteTransactionTest {
    @TempDir
    lateinit var directory: Path
    private lateinit var database: SqliteProbe

    @BeforeEach
    fun createDatabase() {
        database = SqliteProbe(directory.resolve("transactions.sqlite"))
        database.migrations().migrate()
    }

    @Test
    fun committedDataSurvivesClosingEveryConnectionAndReopeningTheFile() {
        database.open().use { connection ->
            connection.autoCommit = false
            connection.insertProbe("committed", "600.00")
            connection.commit()
        }

        val reopened = SqliteProbe(directory.resolve("transactions.sqlite"))
        reopened.open().use { connection ->
            assertThat(connection.probeRows()).containsExactlyEntriesOf(mapOf("committed" to "600.00"))
        }
    }

    @Test
    fun rollingBackAfterAConstraintViolationDiscardsAllWritesInThatTransaction() {
        database.open().use { it.insertProbe("existing", "before") }
        database.open().use { connection ->
            connection.autoCommit = false
            connection.insertProbe("new", "must be rolled back")
            assertThatThrownBy { connection.insertProbe("existing", "duplicate") }
                .isInstanceOf(SQLException::class.java)

            connection.rollback()
        }

        database.open().use { connection ->
            assertThat(connection.probeRows()).containsExactlyEntriesOf(mapOf("existing" to "before"))
        }
    }

    @Test
    fun anotherConnectionCannotReadUncommittedWrites() {
        database.open().use { writer ->
            writer.autoCommit = false
            writer.insertProbe("pending", "not committed")
            try {
                database.open().use { reader -> assertThat(reader.probeRows()).isEmpty() }
            } finally {
                writer.rollback()
            }
        }
    }
}
