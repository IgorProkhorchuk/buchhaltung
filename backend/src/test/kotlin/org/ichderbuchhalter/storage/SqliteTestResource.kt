package org.ichderbuchhalter.storage

import io.quarkus.test.common.QuarkusTestResourceLifecycleManager
import java.nio.file.Files
import java.nio.file.Path

class SqliteTestResource : QuarkusTestResourceLifecycleManager {
    private lateinit var directory: Path

    override fun start(): Map<String, String> {
        directory = Files.createTempDirectory("sqlite-quarkus-test-")
        return mapOf("quarkus.datasource.jdbc.url" to "jdbc:sqlite:${directory.resolve("quarkus.sqlite")}")
    }

    override fun stop() {
        directory.toFile().deleteRecursively()
    }
}
