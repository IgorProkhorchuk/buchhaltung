package org.ichderbuchhalter.core.linkedposting

import org.ichderbuchhalter.core.posting.PostingRow
import org.ichderbuchhalter.core.posting.credit
import org.ichderbuchhalter.core.posting.debit
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal val previousAmount = LinkedPostingExpression.StepAmount("cash-out", 0)

internal fun dependentSpecification(
    expression: LinkedPostingExpression = previousAmount,
    first: List<PostingRow> = cashOut,
    second: List<PostingRow> = bankIn,
    chronology: StepChronology = StepChronology.FIXED,
): LinkedPostingSpecification = LinkedPostingSpecification(
    chronology,
    listOf(linkedStep("cash-out", first), linkedStep("bank-in", second).copy(
        dependencies = second.indices.map { LinkedPostingDependency(it, expression) },
    )),
    LinkedPostingFollowThrough.SUBMITTED_DEPENDENCIES,
)

internal fun firstAmounts(amount: String) = cashOut.map { it.copy(amount = amount) }
internal fun secondAmounts(amount: String) = bankIn.map { it.copy(amount = amount) }

internal fun sum(left: LinkedPostingExpression, right: LinkedPostingExpression) =
    LinkedPostingExpression.Binary(LinkedPostingArithmetic.ADD, left, right)

internal fun difference(left: LinkedPostingExpression, right: LinkedPostingExpression) =
    LinkedPostingExpression.Binary(LinkedPostingArithmetic.SUBTRACT, left, right)

internal fun product(left: LinkedPostingExpression, right: LinkedPostingExpression) =
    LinkedPostingExpression.Binary(LinkedPostingArithmetic.MULTIPLY, left, right)

internal fun constant(value: String) = LinkedPostingExpression.Constant(value)

internal fun assertTransferred(result: LinkedPostingResult, rows: Set<Int> = setOf(0, 1)) {
    val second = result.stepResults[1]
    assertEquals(rows, second.followThroughRows, "Only amounts credited through submitted dependencies are marked")
    assertTrue("follow_through" in second.feedbackCodes, "Explain the propagated earlier error")
    assertTrue(second.posting.isCorrect, "The continuation is correct for the submitted prerequisite")
}

internal fun checkArithmetic(
    expression: LinkedPostingExpression,
    referenceFirst: String,
    referenceSecond: String,
    submittedFirst: String,
    submittedSecond: String,
): LinkedPostingResult = LinkedPostingChecker.check(
    dependentSpecification(expression, firstAmounts(referenceFirst), secondAmounts(referenceSecond)),
    linkedAnswer(firstAmounts(submittedFirst), secondAmounts(submittedSecond)),
)

internal fun splitFirst(transit: String, goods: String, cash: String) =
    listOf(debit("transit", transit), debit("goods", goods), credit("cash", cash))
