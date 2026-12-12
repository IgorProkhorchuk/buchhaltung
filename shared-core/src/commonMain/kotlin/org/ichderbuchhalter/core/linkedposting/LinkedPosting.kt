package org.ichderbuchhalter.core.linkedposting

import org.ichderbuchhalter.core.posting.PostingResult
import org.ichderbuchhalter.core.posting.PostingRow
import org.ichderbuchhalter.core.posting.PostingSpecification

enum class StepChronology { FIXED, UNORDERED }

/** References and step identities have already been validated by the content boundary. */
data class LinkedPostingStep(val id: String, val posting: PostingSpecification)

/** Independent steps only; submitted numeric dependencies will have a separate contract. */
data class LinkedPostingSpecification(val chronology: StepChronology, val steps: List<LinkedPostingStep>)

/** Fixed chronology binds this ID to a document; unordered chronology matches whole blocks. */
data class LinkedPostingAnswerStep(val id: String, val rows: List<PostingRow>)

/** Results follow reference step order; a missing answer has no answerStepId. */
data class LinkedPostingStepResult(val id: String, val answerStepId: String?, val posting: PostingResult)

data class LinkedPostingResult(
    val stepResults: List<LinkedPostingStepResult>,
    val earnedPoints: Int,
    val maxPoints: Int,
    val isCorrect: Boolean,
    val feedbackCodes: Set<String>,
)
