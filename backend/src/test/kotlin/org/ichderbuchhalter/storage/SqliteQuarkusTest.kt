package org.ichderbuchhalter.storage

import io.quarkus.test.common.QuarkusTestResource
import io.quarkus.test.junit.QuarkusTest
import io.quarkus.test.junit.TestProfile
import jakarta.inject.Inject
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.sql.DriverManager
import java.util.UUID
import javax.sql.DataSource

@QuarkusTest
@TestProfile(SqliteCompatibilityProfile::class)
@QuarkusTestResource(SqliteTestResource::class, restrictToAnnotatedClass = true)
class SqliteQuarkusTest {
    @Inject
    lateinit var datasource: DataSource

    @Test
    fun startupProvidesAFileBackedSqliteDatasourceWithBothMigrationsApplied() {
        datasource.connection.use { connection ->
            assertThat(connection.metaData.databaseProductName).isEqualTo("SQLite")
            assertThat(connection.metaData.url).startsWith("jdbc:sqlite:").doesNotContain(":memory:")
            connection.createStatement().use { statement ->
                statement.executeQuery("SELECT version FROM flyway_schema_history WHERE success = 1 ORDER BY installed_rank")
                    .use { rows ->
                        val versions = buildList { while (rows.next()) add(rows.getString("version")) }
                        assertThat(versions).containsExactly("1", "2")
                    }
            }
        }
    }

    @Test
    fun aPooledConnectionCommitsDataThatAnIndependentConnectionCanRead() {
        val id = UUID.randomUUID().toString()
        val url = datasource.connection.use { connection ->
            connection.autoCommit = false
            connection.insertProbe(id, "from Quarkus")
            connection.commit()
            connection.metaData.url
        }
        try {
            DriverManager.getConnection(url).use { connection ->
                assertThat(connection.probeRows()).containsEntry(id, "from Quarkus")
            }
        } finally {
            datasource.connection.use { connection ->
                connection.prepareStatement("DELETE FROM storage_probe WHERE id = ?").use { statement ->
                    statement.setString(1, id)
                    statement.executeUpdate()
                }
            }
        }
    }
}
