package org.ichderbuchhalter.storage

import org.flywaydb.core.Flyway
import java.nio.file.Path
import java.sql.Connection
import java.sql.DriverManager

/** Synthetic schema only: this is not the future attempts or accounts schema. */
internal class SqliteProbe(path: Path) {
    val url = "jdbc:sqlite:${path.toAbsolutePath()}"

    fun open(): Connection = DriverManager.getConnection(url)

    fun migrations(target: String = "latest"): Flyway = Flyway.configure()
        .dataSource(url, null, null)
        .locations("db/sqlite-compatibility")
        .target(target)
        .load()
}

internal fun Connection.insertProbe(id: String, payload: String) {
    prepareStatement("INSERT INTO storage_probe (id, payload) VALUES (?, ?)").use { statement ->
        statement.setString(1, id)
        statement.setString(2, payload)
        statement.executeUpdate()
    }
}

internal fun Connection.probeRows(): Map<String, String> = createStatement().use { statement ->
    statement.executeQuery("SELECT id, payload FROM storage_probe ORDER BY id").use { rows ->
        buildMap { while (rows.next()) put(rows.getString("id"), rows.getString("payload")) }
    }
}
