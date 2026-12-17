package org.ichderbuchhalter.core.calculation

import kotlin.test.*

class CalculationAnswerStructureTest {
    @Test
    fun fieldIdsBindAnswersRegardlessOfSubmissionOrder() {
        val answer = discountAnswer()
        val result = CalculationChecker.check(discountSpecification(), answer.copy(fields = answer.fields.reversed()))

        assertScore(result, 2, 2, true)
        assertEquals(listOf("discount", "payable"), result.fieldResults.map { it.id })
    }

    @Test
    fun duplicateAnswerCannotOfferASecondAttemptOrChangeDependencyInput() {
        val answer = discountAnswer("90.00", "910.00")
        val result = CalculationChecker.check(discountSpecification(), answer.copy(
            fields = answer.fields + CalculationFieldAnswer("discount", "100.00")))

        assertScore(result, 1, 2, false)
        assertTrue("duplicate_field" in result.feedbackCodes)
        assertTransferred(result, "payable", "discount")
    }

    @Test
    fun laterWrongDuplicateDoesNotOverrideTheFirstCorrectAnswer() {
        val answer = discountAnswer()
        val result = CalculationChecker.check(discountSpecification(), answer.copy(
            fields = answer.fields + CalculationFieldAnswer("discount", "90.00")))

        assertScore(result, 2, 2, false)
        assertTrue("duplicate_field" in result.feedbackCodes)
        assertTrue(result.fieldResults.all { it.followThroughSources.isEmpty() })
    }

    @Test
    fun unknownFieldDoesNotIncreaseTheMaximumOrDisappearWithoutDiagnosis() {
        val answer = discountAnswer()
        val result = CalculationChecker.check(discountSpecification(), answer.copy(
            fields = answer.fields + CalculationFieldAnswer("unknown", "10.00")))

        assertScore(result, 2, 2, false)
        assertTrue("extra_field" in result.feedbackCodes)
        assertEquals(2, result.fieldResults.size)
    }

    @Test
    fun repeatedCheckingIsDeterministicAndDoesNotMutateTheAnswerOrReference() {
        val specification = discountSpecification()
        val answer = discountAnswer("90.00", "910.00")
        val beforeFields = specification.fields.toList()
        val beforeAnswer = answer.fields.toList()

        val first = CalculationChecker.check(specification, answer)
        val second = CalculationChecker.check(specification, answer)

        assertEquals(first, second)
        assertEquals(beforeFields, specification.fields)
        assertEquals(beforeAnswer, answer.fields)
        assertScore(second, 1, 2, false)
    }
}
