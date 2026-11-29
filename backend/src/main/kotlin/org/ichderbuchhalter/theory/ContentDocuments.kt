package org.ichderbuchhalter.theory

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ContentCourse(
    @SerialName("schema_version") val schemaVersion: Int,
    val kind: String,
    @SerialName("track_id") val trackId: String,
    val version: Int,
    val currency: String,
    val languages: List<String>,
    @SerialName("base_language") val baseLanguage: String,
    @SerialName("review_status") val reviewStatus: String,
    val modules: List<ContentModule>,
    val accounts: ContentReference,
    val glossary: ContentReference,
)

@Serializable
data class ContentModule(
    val id: String,
    val title: Map<String, String>,
    val prerequisites: List<String>,
    val lessons: List<LessonReference>,
)

@Serializable
data class ContentReference(val version: Int, val file: String)

@Serializable
data class LessonReference(val id: String, val version: Int, val file: String)

@Serializable
data class ContentLesson(
    @SerialName("schema_version") val schemaVersion: Int,
    val kind: String,
    val id: String,
    val version: Int,
    @SerialName("track_id") val trackId: String,
    @SerialName("module_id") val moduleId: String,
    val title: Map<String, String>,
    val level: Int,
    @SerialName("estimated_minutes") val estimatedMinutes: Int,
    val prerequisites: List<String>,
    val metadata: LessonMetadata,
    val theory: Map<String, String>,
    @SerialName("practice_summary") val practiceSummary: Map<String, String>,
    val exercises: List<LessonReference>,
) {
    fun isPublished(languages: List<String>): Boolean =
        metadata.reviewStatus == "verified" && metadata.lastVerifiedDate != null &&
            languages.all {
                metadata.translationReviewStatus[it] == "verified" &&
                    !title[it].isNullOrBlank() && !theory[it].isNullOrBlank()
            }
}

@Serializable
data class LessonMetadata(
    @SerialName("tax_year") val taxYear: Int,
    @SerialName("effective_date") val effectiveDate: String?,
    @SerialName("effective_date_not_applicable_reason") val effectiveDateNotApplicableReason: Map<String, String>? = null,
    val sources: List<ContentSource>,
    @SerialName("review_status") val reviewStatus: String,
    @SerialName("last_verified_date") val lastVerifiedDate: String?,
    @SerialName("translation_review_status") val translationReviewStatus: Map<String, String>,
)

@Serializable
data class ContentSource(val id: String, val url: String)
