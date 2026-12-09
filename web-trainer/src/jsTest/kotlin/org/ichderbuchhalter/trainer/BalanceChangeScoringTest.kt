package org.ichderbuchhalter.trainer

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class BalanceChangeScoringTest {
    private var exercise: BalanceChangeBrowser? = null

    @AfterTest
    fun cleanup() { exercise?.close() }

    @Test
    fun choosingTheCorrectTypeAndEnteringANegativeAmountEarnsTwoPoints() {
        val page = page()
        page.choose("decrease_both")
        page.amount("-70000")
        page.check()

        assertContains(page.result(), "2 / 2")
        assertContains(page.result(), "Відповідь правильна.")
    }

    @Test
    fun wrongTypePreservesTheCorrectDeltaPoint() {
        val page = page()
        page.choose("asset_exchange")
        page.amount("-700,00")
        page.check()

        assertContains(page.result(), "1 / 2")
        assertFalse(page.result().contains("Відповідь правильна."))
    }

    @Test
    fun correctingTheSignReplacesThePartialScoreWithAFullScore() {
        val page = page()
        page.choose("decrease_both")
        page.amount("+700,00")
        page.check()
        assertContains(page.result(), "1 / 2")
        assertFalse(page.result().contains("Відповідь правильна."))

        page.amount("-700,00")
        assertEquals("", page.result())
        page.check()
        assertContains(page.result(), "2 / 2")
        assertContains(page.result(), "Відповідь правильна.")
    }

    @Test
    fun wrongTypeAndDeltaEarnNoPoints() {
        val page = page()
        page.choose("asset_exchange")
        page.amount("0")
        page.check()

        assertContains(page.result(), "0 / 2")
        assertFalse(page.result().contains("Відповідь правильна."))
    }

    @Test
    fun equivalentZeroFormatsEarnFullPointsRatherThanBeingTreatedAsMissing() {
        val page = BalanceChangeBrowser(type = "asset_exchange", delta = "0.00").also { exercise = it }
        page.choose("asset_exchange")
        listOf("0", "0.00", "0,00", "-0,00").forEach { raw ->
            page.amount(raw)
            page.check()
            assertContains(page.result(), "2 / 2", message = raw)
        }
    }

    @Test
    fun typeOnlyExerciseHasNoMoneyFieldAndAwardsOnePointForTheCorrectType() {
        val page = BalanceChangeBrowser(checkDelta = false).also { exercise = it }
        assertNull(page.browser.root.querySelector("input[type='text'], input[type='number']"))
        page.choose("decrease_both")
        page.check()

        assertContains(page.result(), "1 / 1")
        assertContains(page.result(), "Відповідь правильна.")
    }

    private fun page(): BalanceChangeBrowser = BalanceChangeBrowser().also { exercise = it }
}
