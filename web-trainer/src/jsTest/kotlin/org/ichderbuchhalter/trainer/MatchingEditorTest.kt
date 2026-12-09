package org.ichderbuchhalter.trainer

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class MatchingEditorTest {
    private var exercise: MatchingBrowser? = null

    @AfterTest
    fun cleanup() { exercise?.close() }

    @Test
    fun correctPairsEarnTwoPointsAndSwappingThemEarnsZero() {
        val page = page()
        page.select("Термін A", "x")
        page.select("Термін B", "y")
        page.check()
        assertContains(page.result(), "2 / 2")
        assertContains(page.result(), "Відповідь правильна.")

        page.select("Термін A", "y")
        page.select("Термін B", "x")
        page.check()
        assertContains(page.result(), "0 / 2")
        assertFalse(page.result().contains("Відповідь правильна."))
        assertEquals("true", page.field("Термін A").getAttribute("aria-invalid"))
        assertEquals("true", page.field("Термін B").getAttribute("aria-invalid"))
    }

    @Test
    fun unansweredPairsEarnNoPointsAndDoNotCancelOtherCorrectPairs() {
        val page = page()
        page.check()
        assertContains(page.result(), "0 / 2")
        page.select("Термін A", "x")
        page.check()
        assertContains(page.result(), "1 / 2")
        assertEquals("true", page.field("Термін B").getAttribute("aria-invalid"))

        page.select("Термін A", "")
        page.check()
        assertContains(page.result(), "0 / 2")
    }

    @Test
    fun forbiddenRightReusePreservesOnePointAndCanBeCorrected() {
        val page = page()
        page.select("Термін A", "x")
        page.select("Термін B", "x")
        page.check()

        assertContains(page.result(), "1 / 2")
        assertContains(page.result(), "Правий елемент використано кілька разів.")
        assertFalse(page.result().contains("Відповідь правильна."))
        page.select("Термін B", "y")
        assertEquals("", page.result())
        page.check()
        assertContains(page.result(), "2 / 2")
        assertContains(page.result(), "Відповідь правильна.")
    }

    @Test
    fun allowedRightReuseLetsBothCorrectPairsEarnTheirPoints() {
        val page = MatchingBrowser(reuseRight = true).also { exercise = it }
        page.select("Термін A", "x")
        page.select("Термін B", "x")
        page.check()

        assertContains(page.result(), "2 / 2")
        assertContains(page.result(), "Відповідь правильна.")
    }

    @Test
    fun changingLanguageAndRemountingKeepsTheSelectedRightIds() {
        val page = page()
        page.select("Термін A", "x")
        page.select("Термін B", "y")

        page.browser.remount(matchingFixture(language = "de"))

        assertEquals("x", page.field("Begriff A").value)
        assertEquals("y", page.field("Begriff B").value)
        page.check("Prüfen")
        assertContains(page.result(), "2 / 2")
        assertContains(page.result(), "Die Antwort ist richtig.")
    }

    private fun page(): MatchingBrowser = MatchingBrowser().also { exercise = it }
}
