package org.ichderbuchhalter.core.linkedposting

import org.ichderbuchhalter.core.posting.PostingResult
import org.ichderbuchhalter.core.posting.PostingRow
import org.ichderbuchhalter.core.posting.PostingSpecification

enum class StepChronology { FIXED, UNORDERED }
enum class LinkedPostingFollowThrough { NONE, SUBMITTED_DEPENDENCIES }

/** References and step identities have already been validated by the content boundary. */
data class LinkedPostingStep(
    val id: String,
    val posting: PostingSpecification,
    val dependencies: List<LinkedPostingDependency> = emptyList(),
)

/** Dependency addresses and expressions have already been validated by the content boundary. */
data class LinkedPostingSpecification(
    val chronology: StepChronology,
    val steps: List<LinkedPostingStep>,
    val followThrough: LinkedPostingFollowThrough = LinkedPostingFollowThrough.NONE,
)

/** Fixed chronology binds this ID to a document; unordered chronology matches whole blocks. */
data class LinkedPostingAnswerStep(val id: String, val rows: List<PostingRow>)

/**
 * Results follow reference step order; a missing answer has no answerStepId.
 * followThroughRows identify amount credits obtained only through a submitted dependency,
 * using positions in the selected authored reference even when a derived variant wins.
 * Step feedback explains propagation or unavailable dependencies separately from posting errors.
 */
data class LinkedPostingStepResult(
    val id: String,
    val answerStepId: String?,
    val posting: PostingResult,
    val followThroughRows: Set<Int> = emptySet(),
    val feedbackCodes: Set<String> = emptySet(),
)

data class LinkedPostingResult(
    val stepResults: List<LinkedPostingStepResult>,
    val earnedPoints: Int,
    val maxPoints: Int,
    val isCorrect: Boolean,
    val feedbackCodes: Set<String>,
)
