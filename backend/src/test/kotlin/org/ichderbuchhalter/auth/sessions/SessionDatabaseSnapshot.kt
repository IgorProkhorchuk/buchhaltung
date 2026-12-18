package org.ichderbuchhalter.auth.sessions

import java.util.HexFormat
import javax.sql.DataSource

/** Inspect persisted values without prescribing a session table name or its layout. */
internal class SessionDatabaseSnapshot(private val datasource: DataSource) {
    fun values(): Set<String> = datasource.connection.use { connection ->
        val tables = connection.metaData.getTables(null, null, "%", arrayOf("TABLE")).use { rows ->
            buildList { while (rows.next()) add(rows.getString("TABLE_NAME")) }
        }
        buildSet {
            for (table in tables) {
                val quoted = "\"${table.replace("\"", "\"\"")}\""
                connection.createStatement().use { statement ->
                    statement.executeQuery("SELECT * FROM $quoted").use { rows ->
                        while (rows.next()) {
                            for (column in 1..rows.metaData.columnCount) {
                                when (val value = rows.getObject(column)) {
                                    is String -> add(value)
                                    is ByteArray -> add(HexFormat.of().formatHex(value))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
