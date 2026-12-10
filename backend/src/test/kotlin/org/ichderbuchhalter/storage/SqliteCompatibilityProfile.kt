package org.ichderbuchhalter.storage

import io.quarkus.test.junit.QuarkusTestProfile

class SqliteCompatibilityProfile : QuarkusTestProfile {
    override fun getConfigOverrides(): Map<String, String> = mapOf(
        "quarkus.datasource.db-kind" to "other",
        "quarkus.datasource.jdbc.driver" to "org.sqlite.JDBC",
        "quarkus.datasource.jdbc.transactions" to "disabled",
        "quarkus.datasource.devservices.enabled" to "false",
        "quarkus.flyway.locations" to "db/sqlite-compatibility",
        "quarkus.flyway.migrate-at-start" to "true",
        "quarkus.flyway.clean-disabled" to "true",
    )
}
