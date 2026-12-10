package org.ichderbuchhalter.trainer

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFalse

class AuthorFeedbackTest {
    private var browser: PostingBrowser? = null

    @AfterTest
    fun cleanup() { browser?.close() }

    @Test
    fun wrongChoiceUsesTheAuthoredIncorrectMessageWithoutRevealingHelp() {
        val page = page(exerciseWithHelp())
        page.choice("Варіант Б").click()
        page.clickButton(page.root, "Перевірити")

        assertContains(page.resultText(), "0 / 1")
        assertContains(page.resultText(), "AUTHOR GENERAL ERROR")
        assertFalse(visibleExerciseText(page).contains("AUTHOR HINT ONE"))
        assertFalse(visibleExerciseText(page).contains("AUTHOR SOLUTION"))
    }

    @Test
    fun theSpecificErrorCodeTakesPrecedenceOverTheGeneralAuthoredMessage() {
        val page = balancePage()
        page.check()

        assertContains(page.result(), "1 / 2")
        assertContains(page.result(), "AUTHOR DELTA ERROR")
        assertFalse(page.result().contains("AUTHOR GENERAL ERROR"))
    }

    @Test
    fun theGeneralAuthoredMessageIsUsedWhenTheSpecificCodeIsAbsent() {
        val data = exerciseWithHelp(balanceChangeFixture())
        data.exercise.feedback = JSON.parse<dynamic>("""{"incorrect":{"uk":"AUTHOR GENERAL ERROR"}}""")
        val page = balancePage(data)
        page.check()

        assertContains(page.result(), "1 / 2")
        assertContains(page.result(), "AUTHOR GENERAL ERROR")
    }

    @Test
    fun aMissingAuthorMessageKeepsTheBuiltInErrorExplanation() {
        val data = exerciseWithHelp(balanceChangeFixture())
        data.exercise.feedback = JSON.parse<dynamic>("{}")
        val page = balancePage(data)
        page.check()

        assertContains(page.result(), "1 / 2")
        assertContains(page.result(), "Неправильна зміна підсумку балансу.")
    }

    @Test
    fun postingErrorsSelectTheAuthorExplanationByCodeWithoutChangingComponentPoints() {
        val page = page(exerciseWithHelp(postingFixture()))
        page.type("Дебет", "account", "1010")
        page.type("Дебет", "amount", "50000")
        page.type("Кредит", "account", "2020")
        page.type("Кредит", "amount", "50000")
        page.clickButton(page.root, "Перевірити")

        assertContains(page.resultText(), "2 / 4")
        assertContains(page.resultText(), "AUTHOR AMOUNT ERROR")
        assertFalse(page.resultText().contains("AUTHOR GENERAL ERROR"))
    }

    @Test
    fun classificationUsesTheMisclassifiedCodeForTheAuthorExplanation() {
        val page = assignmentPage(exerciseWithHelp(classificationHelpFixture()))
        page.select("Термін A", "y")
        page.select("Термін B", "x")
        page.check()

        assertContains(page.result(), "0 / 2")
        assertContains(page.result(), "AUTHOR CLASSIFICATION ERROR")
        assertFalse(page.result().contains("AUTHOR GENERAL ERROR"))
    }

    @Test
    fun matchingUsesTheGeneralAuthorExplanationWhenNoSpecificOneIsProvided() {
        val page = assignmentPage(exerciseWithHelp(matchingFixture()))
        page.select("Термін A", "y")
        page.select("Термін B", "x")
        page.check()

        assertContains(page.result(), "0 / 2")
        assertContains(page.result(), "AUTHOR GENERAL ERROR")
    }

    @Test
    fun theSameErrorCodeUsesTheNewLanguagesAuthorMessageAfterRemounting() {
        val page = balancePage()
        page.check()
        assertContains(page.result(), "AUTHOR DELTA ERROR")

        page.browser.remount(exerciseWithHelp(balanceChangeFixture(language = "de")))
        page.check("Prüfen")

        assertContains(page.result(), "1 / 2")
        assertContains(page.result(), "AUTOR BETRAGSFEHLER")
        assertFalse(page.result().contains("AUTHOR DELTA ERROR"))
    }

    private fun page(data: dynamic): PostingBrowser = PostingBrowser().also {
        browser = it
        it.mount(data)
    }

    private fun assignmentPage(data: dynamic): MatchingBrowser = MatchingBrowser().also {
        browser = it.browser
        it.browser.remount(data)
    }

    private fun balancePage(data: dynamic = exerciseWithHelp(balanceChangeFixture())): BalanceChangeBrowser {
        val page = BalanceChangeBrowser()
        browser = page.browser
        page.browser.remount(data)
        page.choose("decrease_both")
        page.amount("70000")
        return page
    }
}
