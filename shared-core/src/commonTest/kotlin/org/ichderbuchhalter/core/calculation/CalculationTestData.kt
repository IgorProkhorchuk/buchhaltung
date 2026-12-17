package org.ichderbuchhalter.core.calculation

import org.ichderbuchhalter.core.posting.PostingRow
import org.ichderbuchhalter.core.posting.PostingSide
import org.ichderbuchhalter.core.posting.PostingSpecification
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal fun constant(value: String) = CalculationExpression.Constant(value)
internal fun answerField(id: String) = CalculationExpression.Answer(id)
internal fun parameter(id: String) = CalculationExpression.Parameter(id)
internal fun add(a: CalculationExpression, b: CalculationExpression) =
    CalculationExpression.Binary(CalculationArithmetic.ADD, a, b)
internal fun subtract(a: CalculationExpression, b: CalculationExpression) =
    CalculationExpression.Binary(CalculationArithmetic.SUBTRACT, a, b)
internal fun multiply(a: CalculationExpression, b: CalculationExpression) =
    CalculationExpression.Binary(CalculationArithmetic.MULTIPLY, a, b)

internal fun discountSpecification() = CalculationSpecification(
    mapOf("base" to "1000.00", "rate" to "0.10"),
    listOf(
        CalculationField("discount", "100.00", CalculationExpression.Round(multiply(parameter("base"), parameter("rate")), 2)),
        CalculationField("payable", "900.00", subtract(parameter("base"), answerField("discount"))),
    ),
    CalculationFollowThrough.SUBMITTED_DEPENDENCIES,
)

internal fun discountAnswer(discount: String? = "100.00", payable: String? = "900.00") = CalculationAnswer(
    listOf(CalculationFieldAnswer("discount", discount), CalculationFieldAnswer("payable", payable)),
)

internal fun assertScore(result: CalculationResult, earned: Int, maximum: Int, correct: Boolean) {
    assertEquals(earned, result.earnedPoints)
    assertEquals(maximum, result.maxPoints)
    assertEquals(correct, result.isCorrect)
}

internal fun assertTransferred(result: CalculationResult, id: String, vararg sources: String) {
    val field = result.fieldResults.single { it.id == id }
    assertEquals(1, field.earnedPoints)
    assertTrue("follow_through" in field.feedbackCodes)
    assertEquals(sources.toSet(), field.followThroughSources)
    assertFalse(result.isCorrect)
}

internal fun transferArithmetic(
    expression: CalculationExpression,
    referenceSource: String,
    referenceResult: String,
    submittedSource: String,
    submittedResult: String,
    kind: CalculationInputKind = CalculationInputKind.MONEY,
    scale: Int = 2,
): CalculationResult = CalculationChecker.check(
    CalculationSpecification(emptyMap(), listOf(
        CalculationField("source", referenceSource, constant(referenceSource), kind, scale),
        CalculationField("result", referenceResult, expression, kind, scale),
    ), CalculationFollowThrough.SUBMITTED_DEPENDENCIES),
    CalculationAnswer(listOf(CalculationFieldAnswer("source", submittedSource), CalculationFieldAnswer("result", submittedResult))),
)

internal fun finalPosting(amount: String = "900.00") = listOf(
    PostingRow("bank", PostingSide.DEBIT, amount), PostingRow("receivable", PostingSide.CREDIT, amount),
)
internal fun postingSpecification() = PostingSpecification(setOf("bank", "receivable"), listOf(finalPosting()))
