package org.ichderbuchhalter.trainer

import kotlin.test.*

class FullCycleFeedbackTest {
    private var browser: PostingBrowser? = null

    @AfterTest
    fun cleanup() { browser?.close() }

    @Test
    fun aCorrectContinuationOfAWrongPostingShowsTheSourceWithoutRepairingTheOperationScore() {
        val editor = editor()
        editor.fillCorrect()
        editor.fillOperation(1, "2020", "1010", "19000")
        editor.closing("1010", "10000", "19000", "91000")
        editor.closing("2020", "19000", "10000", "9000")
        editor.balance(4, "1010", "91000")
        editor.balance(4, "2020", "9000")
        editor.check()

        assertContains(editor.result(), "21 / 23")
        assertContains(editor.stageResult(2), "6 / 8")
        assertContains(editor.stageResult(3), "9 / 9")
        assertContains(editor.stageResult(4), "3 / 3")
        assertContains(editor.stageResult(3), "AUTHOR CARRIED")
        assertContains(editor.stageResult(3), "OP-out-uk")
        assertContains(editor.stageResult(4), "OP-out-uk")
        assertFalse(editor.visible().contains("Засвоєно самостійно"))
    }

    @Test
    fun aMissingOpeningValueCannotBeUsedAsZeroToCreditAnInventedClosingBalance() {
        val editor = editor()
        editor.fillCorrect()
        editor.type(editor.amount(1, "1010"), "")
        editor.balance(3, "1010", "10000", credit = true)
        editor.check()

        assertContains(editor.result(), "21 / 23")
        assertContains(editor.stageResult(3), "8 / 9")
        assertContains(editor.stageResult(3), "AUTHOR UNAVAILABLE")
        assertEquals("", editor.amount(1, "1010").value)
    }

    @Test
    fun aCopiedWrongClosingBalanceEarnsTransferCreditButStillExplainsTheUnbalancedFinalStage() {
        val editor = editor()
        editor.fillCorrect()
        editor.balance(3, "1010", "80000")
        editor.balance(4, "1010", "80000")
        editor.check()

        assertContains(editor.result(), "22 / 23")
        assertContains(editor.stageResult(4), "3 / 3")
        assertContains(editor.stageResult(4), "AUTHOR CARRIED")
        assertContains(editor.stageResult(4), "Тестовий актив A")
        assertContains(editor.visible(), "AUTHOR UNBALANCED")
        assertFalse(editor.visible().contains("Засвоєно самостійно"))
    }

    @Test
    fun aRequiredAccountRemainsDiagnosedAsUnclosedEvenWhenTheLearnerWritesTheCanonicalZero() {
        val editor = editor(fullCycleFixture(closed = true))
        editor.fillCorrect(closed = true)
        editor.fillOperation(1, "2020", "1010", "19000")
        editor.check()

        assertContains(editor.result(), "21 / 23")
        assertContains(editor.visible(), "AUTHOR UNCLOSED")
        assertContains(editor.stageResult(3), "Тестовий актив B")
        assertFalse(editor.visible().contains("Засвоєно самостійно"))
    }

    @Test
    fun copiedZeroOnTheWrongNormalSideCannotEarnClosingOrFinalBalancePoints() {
        val editor = editor(fullCycleFixture(closed = true))
        editor.fillCorrect(closed = true)
        editor.chooseSide(3, "2020", credit = true)
        editor.chooseSide(4, "2020", credit = true)
        editor.check()

        assertContains(editor.result(), "21 / 23")
        assertContains(editor.stageResult(3), "8 / 9")
        assertContains(editor.stageResult(4), "2 / 3")
    }

    private fun editor(data: dynamic = fullCycleFixture()): FullCycleControls {
        val page = PostingBrowser()
        browser = page
        page.mount(data)
        return FullCycleControls(page.root, data.language as String)
    }
}
