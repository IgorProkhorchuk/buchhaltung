package org.ichderbuchhalter.core.calculation

import kotlin.test.*

class CalculationFollowThroughTest {
    @Test
    fun consistentContinuationEarnsItsPointAndIdentifiesTheEarlierError() {
        val result = CalculationChecker.check(discountSpecification(), discountAnswer("90.00", "910.00"))

        assertScore(result, 1, 2, false)
        assertEquals(0, result.fieldResults[0].earnedPoints)
        assertTrue("wrong_amount" in result.fieldResults[0].feedbackCodes)
        assertTransferred(result, "payable", "discount")
    }

    @Test
    fun canonicalAnswerHasPriorityEvenWhenEarlierInputIsWrong() {
        val result = CalculationChecker.check(discountSpecification(), discountAnswer("90.00", "900.00"))

        assertScore(result, 1, 2, false)
        assertTrue(result.fieldResults[1].feedbackCodes.isEmpty())
        assertTrue(result.fieldResults[1].followThroughSources.isEmpty())
    }

    @Test
    fun nonePolicyDisablesCreditForSubmittedDependencies() {
        val result = CalculationChecker.check(discountSpecification().copy(followThrough = CalculationFollowThrough.NONE),
            discountAnswer("90.00", "910.00"))

        assertScore(result, 0, 2, false)
        assertTrue(result.fieldResults.all { it.followThroughSources.isEmpty() })
    }

    @Test
    fun inconsistentContinuationDoesNotEarnCreditMerelyBecauseTheSourceWasWrong() {
        val result = CalculationChecker.check(discountSpecification(), discountAnswer("90.00", "920.00"))

        assertScore(result, 0, 2, false)
        assertTrue(result.fieldResults[1].followThroughSources.isEmpty())
    }

    @Test
    fun thirdFieldPreservesTheRootErrorThroughACorrectlyDerivedIntermediateField() {
        val specification = withThirdField()
        val result = CalculationChecker.check(specification, withThirdAnswer("910.00", "91.00"))

        assertScore(result, 2, 3, false)
        assertTransferred(result, "payable", "discount")
        assertTransferred(result, "tax", "discount")
    }

    @Test
    fun independentIntermediateErrorBecomesTheSourceOfItsOwnContinuation() {
        val result = CalculationChecker.check(withThirdField(), withThirdAnswer("920.00", "92.00"))

        assertScore(result, 1, 3, false)
        assertTransferred(result, "tax", "payable")
    }

    @Test
    fun independentWrongSourcesAreBothNamedWithoutDuplicatingPoints() {
        val specification = CalculationSpecification(emptyMap(), listOf(
            CalculationField("a", "100.00", constant("100.00")),
            CalculationField("b", "20.00", constant("20.00")),
            CalculationField("net", "80.00", subtract(answerField("a"), answerField("b"))),
        ), CalculationFollowThrough.SUBMITTED_DEPENDENCIES)
        val result = CalculationChecker.check(specification, CalculationAnswer(listOf(
            CalculationFieldAnswer("a", "90.00"), CalculationFieldAnswer("b", "15.00"), CalculationFieldAnswer("net", "75.00"),
        )))

        assertScore(result, 1, 3, false)
        assertTransferred(result, "net", "a", "b")
    }

    @Test
    fun constantFormulaDoesNotAcquireAnUnrelatedEarlierError() {
        val specification = discountSpecification().copy(fields = listOf(
            discountSpecification().fields[0], CalculationField("payable", "900.00", constant("900.00")),
        ))
        val result = CalculationChecker.check(specification, discountAnswer("90.00", "910.00"))

        assertScore(result, 0, 2, false)
        assertTrue(result.fieldResults[1].followThroughSources.isEmpty())
    }

    @Test
    fun explicitToleranceAlsoAppliesToTheDerivedResult() {
        val result = CalculationChecker.check(discountSpecification().copy(tolerance = "0.01"), discountAnswer("90.00", "910.01"))

        assertScore(result, 1, 2, false)
        assertTransferred(result, "payable", "discount")
    }

    private fun withThirdField() = discountSpecification().let { it.copy(fields = it.fields +
        CalculationField("tax", "90.00", multiply(answerField("payable"), parameter("rate")))) }

    private fun withThirdAnswer(payable: String, tax: String) = discountAnswer("90.00", payable).let {
        it.copy(fields = it.fields + CalculationFieldAnswer("tax", tax))
    }
}
