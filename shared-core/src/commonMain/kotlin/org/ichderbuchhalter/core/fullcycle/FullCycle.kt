package org.ichderbuchhalter.core.fullcycle

import org.ichderbuchhalter.core.posting.PostingResult
import org.ichderbuchhalter.core.posting.PostingRow
import org.ichderbuchhalter.core.posting.PostingSide
import org.ichderbuchhalter.core.posting.PostingSpecification

data class FullCycleOperation(val id: String, val posting: PostingSpecification)
data class FullCycleOperationAnswer(val id: String, val rows: List<PostingRow>)

/** Turnovers exclude opening balances; null amounts denote unfinished answer fields. */
data class FullCycleAccountClosing(
    val accountId: String,
    val debitTurnover: String?,
    val creditTurnover: String?,
    val balance: PostingRow,
)

/** Author references and account metadata have already passed content validation. */
data class FullCycleSpecification(
    val opening: List<PostingRow>,
    val operations: List<FullCycleOperation>,
    val closingReference: List<FullCycleAccountClosing>,
    val balanceReference: List<PostingRow>,
    val normalSides: Map<String, PostingSide>,
    val mustCloseAccountIds: Set<String> = emptySet(),
)

/**
 * Duplicate identities are diagnosed and only the first entry is scored.
 * Missing or nonnumeric amounts are unavailable dependencies, never implicit zeroes.
 */
data class FullCycleAnswer(
    val opening: List<PostingRow>,
    val operations: List<FullCycleOperationAnswer>,
    val closing: List<FullCycleAccountClosing>,
    val balance: List<PostingRow>,
)

enum class FullCycleStage { OPENING, OPERATION, CLOSING }
data class FullCycleSource(val stage: FullCycleStage, val id: String)

/** Each scalar component has one point; provenance identifies earlier mistakes, not translated text. */
data class FullCycleComponentResult(
    val earnedPoints: Int,
    val feedbackCodes: Set<String> = emptySet(),
    val followThroughSources: Set<FullCycleSource> = emptySet(),
)

data class FullCycleBalanceResult(val accountId: String, val score: FullCycleComponentResult)
data class FullCycleOperationResult(val id: String, val posting: PostingResult)
data class FullCycleClosingResult(
    val accountId: String,
    val debitTurnover: FullCycleComponentResult,
    val creditTurnover: FullCycleComponentResult,
    val balance: FullCycleComponentResult,
)

/** Results follow reference order; diagnostic errors can prevent correctness even at full points. */
data class FullCycleResult(
    val openingResults: List<FullCycleBalanceResult>,
    val operationResults: List<FullCycleOperationResult>,
    val closingResults: List<FullCycleClosingResult>,
    val balanceResults: List<FullCycleBalanceResult>,
    val earnedPoints: Int,
    val maxPoints: Int,
    val isCorrect: Boolean,
    val feedbackCodes: Set<String>,
)
