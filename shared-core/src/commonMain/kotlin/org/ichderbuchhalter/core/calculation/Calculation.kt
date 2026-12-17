package org.ichderbuchhalter.core.calculation

import org.ichderbuchhalter.core.posting.PostingResult
import org.ichderbuchhalter.core.posting.PostingRow
import org.ichderbuchhalter.core.posting.PostingSpecification

enum class CalculationInputKind { MONEY, DECIMAL }
enum class CalculationFollowThrough { NONE, SUBMITTED_DEPENDENCIES }

data class CalculationField(
    val id: String,
    val reference: String,
    val formula: CalculationExpression,
    val inputKind: CalculationInputKind = CalculationInputKind.MONEY,
    val scale: Int = 2,
)

/** Author references, ordered dependencies and explicit formula rounding are content-validated. */
data class CalculationSpecification(
    val parameters: Map<String, String>,
    val fields: List<CalculationField>,
    val followThrough: CalculationFollowThrough = CalculationFollowThrough.NONE,
    val tolerance: String = "0.00",
    val posting: PostingSpecification? = null,
)

/** Values use canonical decimal strings; null is unfinished, malformed values must be diagnosed. */
data class CalculationFieldAnswer(val id: String, val value: String?)
data class CalculationAnswer(val fields: List<CalculationFieldAnswer>, val posting: List<PostingRow>? = null)

/** Provenance identifies root field errors, independent of translated labels. */
data class CalculationFieldResult(
    val id: String,
    val earnedPoints: Int,
    val feedbackCodes: Set<String> = emptySet(),
    val followThroughSources: Set<String> = emptySet(),
)

data class CalculationResult(
    val fieldResults: List<CalculationFieldResult>,
    val posting: PostingResult?,
    val earnedPoints: Int,
    val maxPoints: Int,
    val isCorrect: Boolean,
    val feedbackCodes: Set<String>,
)
