package org.ichderbuchhalter.content

import java.math.BigInteger
import java.net.URI
import java.time.LocalDate

/** Validates publication metadata; editorial drafts may still have incomplete metadata. */
internal object ContentMetadata {
    fun published(value: Any?, languages: List<String>, reviewed: Boolean): Boolean {
        if (!reviewed) return false
        val metadata = field("метадані") { mapping(value) }
        field("tax_year") {
            val year = metadata["tax_year"]
            require(year is Int || year is Long || year is BigInteger) { "Потрібен цілий рік" }
        }
        effectiveDate(metadata, languages)
        sources(metadata)
        val status = field("review_status") { status(metadata["review_status"]) }
        field("last_verified_date") {
            require(metadata.containsKey("last_verified_date")) { "Потрібна дата або null до перевірки" }
            val date = metadata["last_verified_date"]
            if (status == "verified" || date != null) date(date)
        }
        val translations = field("translation_review_status") {
            val reviews = mapping(metadata["translation_review_status"])
            languages.map { language -> field(language) { status(reviews[language]) } }
        }
        return status == "verified" && translations.all { it == "verified" }
    }

    private fun effectiveDate(metadata: Map<String, Any?>, languages: List<String>) {
        field("effective_date") {
            require(metadata.containsKey("effective_date")) { "Потрібна дата або null із поясненням" }
            metadata["effective_date"]?.let { date(it) }
        }
        if (metadata["effective_date"] == null) field("effective_date_not_applicable_reason") {
            val reasons = mapping(metadata["effective_date_not_applicable_reason"])
            languages.forEach { reasons.text(it) }
        }
    }

    private fun sources(metadata: Map<String, Any?>) = field("sources") {
        val sources = metadata.items("sources")
        require(sources.isNotEmpty()) { "Потрібне хоча б одне джерело" }
        val ids = mutableSetOf<String>()
        sources.forEach { value ->
            val source = mapping(value)
            require(ids.add(source.text("id"))) { "ID джерела повторюється" }
            val url = URI(source.text("url"))
            require(url.scheme in setOf("http", "https") && !url.host.isNullOrBlank()) {
                "Потрібен абсолютний HTTP(S) URL джерела"
            }
        }
    }

    private fun status(value: Any?): String {
        require(value in setOf("draft", "in_review", "verified", "deprecated")) { "Невідомий статус «$value»" }
        return value as String
    }

    private fun date(value: Any?) {
        require(value is String && value.matches(Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}"))) {
            "Потрібна ISO-дата YYYY-MM-DD"
        }
        LocalDate.parse(value)
    }

    private fun <T> field(name: String, action: () -> T): T = try {
        action()
    } catch (error: Exception) {
        throw IllegalArgumentException("$name: ${error.message}", error)
    }
}
