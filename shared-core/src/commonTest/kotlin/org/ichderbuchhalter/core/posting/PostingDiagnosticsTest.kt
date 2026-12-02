package org.ichderbuchhalter.core.posting

import org.ichderbuchhalter.core.money.MoneyInput
import org.ichderbuchhalter.core.money.MoneyInputResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class PostingDiagnosticsTest {
    @Test
    fun mirroredSidesKeepSameSideAmountPointsAndExplainTheMirrorError() {
        val result = PostingChecker.check(simpleSpecification(), listOf(
            debit("bank", "600.00"), credit("cash", "600.00"),
        ))

        assertScore(result, earned = 2, maximum = 4, correct = false)
        assertTrue("mirrored_sides" in result.feedbackCodes)
    }

    @Test
    fun imbalanceIsExplainedWithoutCancellingCorrectComponentPoints() {
        val result = PostingChecker.check(simpleSpecification(), listOf(
            debit("cash", "600.00"), credit("bank", "500.00"),
        ))

        assertScore(result, earned = 3, maximum = 4, correct = false)
        assertTrue("unbalanced" in result.feedbackCodes)
        assertTrue("wrong_amount" in result.feedbackCodes)
    }

    @Test
    fun balancedExtraRowsPreventFullCorrectnessEvenWithAllReferencePoints() {
        val result = PostingChecker.check(simpleSpecification(), listOf(
            debit("cash", "600.00"), credit("bank", "600.00"),
            debit("expense", "10.00"), credit("payable", "10.00"),
        ))

        assertScore(result, earned = 4, maximum = 4, correct = false)
        assertTrue("extra_row" in result.feedbackCodes)
        assertTrue("unbalanced" !in result.feedbackCodes)
    }

    @Test
    fun completelyEmptyRowsAreIgnoredWithoutAnIncompleteWarning() {
        val result = PostingChecker.check(simpleSpecification(), listOf(
            debit(), debit("cash", "600.00"), credit("bank", "600.00"), credit(),
        ))

        assertScore(result, earned = 4, maximum = 4, correct = true)
        assertTrue(result.feedbackCodes.isEmpty())
    }

    @Test
    fun missingAmountPreservesTheAccountPointAndExplainsIncompleteInput() {
        val result = PostingChecker.check(simpleSpecification(), listOf(
            debit("cash"), credit("bank", "600.00"),
        ))

        assertScore(result, earned = 3, maximum = 4, correct = false)
        assertTrue("incomplete" in result.feedbackCodes)
        assertEquals(1, result.rowScores[0].accountPoints)
        assertEquals(0, result.rowScores[0].amountPoints)
    }

    @Test
    fun missingAccountPreservesTheAmountPointAndExplainsIncompleteInput() {
        val result = PostingChecker.check(simpleSpecification(), listOf(
            debit(amount = "600.00"), credit("bank", "600.00"),
        ))

        assertScore(result, earned = 3, maximum = 4, correct = false)
        assertTrue("incomplete" in result.feedbackCodes)
        assertEquals(0, result.rowScores[0].accountPoints)
        assertEquals(1, result.rowScores[0].amountPoints)
    }

    @Test
    fun unknownAccountDoesNotSuppressAnOtherwiseCorrectAmount() {
        val result = PostingChecker.check(simpleSpecification(), listOf(
            debit("unknown-account", "600.00"), credit("bank", "600.00"),
        ))

        assertScore(result, earned = 3, maximum = 4, correct = false)
        assertTrue("wrong_account" in result.feedbackCodes)
    }

    @Test
    fun anEmptyAnswerKeepsTheReferenceMaximumAndEarnsNoPoints() {
        val result = PostingChecker.check(simpleSpecification(), emptyList())

        assertScore(result, earned = 0, maximum = 4, correct = false)
    }

    @Test
    fun equivalentMoneyInputFormatsProduceTheSameScoresAndExplanationCodes() {
        val results = listOf("60000", "600,00", "600.00", "€600,00", "600.00 EUR").map { raw ->
            val amount = assertIs<MoneyInputResult.Complete>(MoneyInput.parse(raw, "EUR")).canonical
            PostingChecker.check(simpleSpecification(), listOf(
                debit("goods", amount), credit("bank", amount),
            ))
        }

        results.forEach {
            assertScore(it, earned = 3, maximum = 4, correct = false)
            assertEquals(results.first().feedbackCodes, it.feedbackCodes)
            assertTrue("wrong_account" in it.feedbackCodes)
        }
    }
}
