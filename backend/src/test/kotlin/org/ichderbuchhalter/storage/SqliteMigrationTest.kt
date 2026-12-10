package org.ichderbuchhalter.storage

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class SqliteMigrationTest {
    @TempDir
    lateinit var directory: Path

    @Test
    fun anEmptyFileIsCreatedAndMigratedToTheLatestSchema() {
        val file = directory.resolve("empty.sqlite")
        val database = SqliteProbe(file)

        val result = database.migrations().migrate()

        assertThat(file).isRegularFile()
        assertThat(result.migrationsExecuted).isEqualTo(2)
        database.open().use { connection ->
            connection.insertProbe("first", "600.00")
            connection.createStatement().use { statement ->
                statement.executeQuery("SELECT revision FROM storage_probe WHERE id = 'first'").use { rows ->
                    assertThat(rows.next()).isTrue()
                    assertThat(rows.getInt("revision")).isEqualTo(1)
                }
            }
        }
    }

    @Test
    fun upgradingAnExistingSchemaAndReplayingMigrationsPreservesStoredData() {
        val database = SqliteProbe(directory.resolve("upgrade.sqlite"))
        database.migrations("1").migrate()
        database.open().use { it.insertProbe("existing", "600.00") }

        assertThat(database.migrations().migrate().migrationsExecuted).isEqualTo(1)
        assertThat(database.migrations().migrate().migrationsExecuted).isZero()

        database.open().use { connection ->
            assertThat(connection.probeRows()).containsExactlyEntriesOf(mapOf("existing" to "600.00"))
            connection.createStatement().use { statement ->
                statement.executeQuery("SELECT revision FROM storage_probe WHERE id = 'existing'").use { rows ->
                    assertThat(rows.next()).isTrue()
                    assertThat(rows.getInt("revision")).isEqualTo(1)
                }
            }
        }
    }
}
