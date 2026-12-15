package org.ichderbuchhalter.trainer

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LinkedPostingEditorTest {
    private var page: LinkedPostingBrowser? = null

    @AfterTest
    fun cleanup() { page?.browser?.close() }

    @Test
    fun twoAccessibleStepsHaveOneCheckActionAndAnEmptyAnswerKeepsTheFullMaximum() {
        val editor = editor()
        val buttons = editor.root.querySelectorAll("button")
        assertEquals(1, (0 until (buttons.length as Int)).count { buttons.item(it).textContent.trim() == "Перевірити" })

        editor.check()

        assertContains(editor.result(), "0 / 8")
        assertContains(editor.stepResult(1), "0 / 4")
        assertContains(editor.stepResult(2), "0 / 4")
        assertEquals("polite", editor.summary().getAttribute("aria-live"))
    }

    @Test
    fun equivalentMoneyFormatsEarnFullPointsAcrossBothDocumentSteps() {
        val editor = editor()
        editor.fillCorrect()
        editor.type(2, false, "amount", "€600,00")
        editor.type(2, true, "amount", "600.00 EUR")

        editor.check()

        assertContains(editor.result(), "8 / 8")
        assertContains(editor.stepResult(1), "4 / 4")
        assertContains(editor.stepResult(2), "4 / 4")
        assertContains(editor.visibleText(), "Засвоєно самостійно")
        assertFalse(editor.result().contains("Відповідь містить помилки"))
    }

    @Test
    fun aWrongAmountOnlyReducesItsOwnStepAndExplainsTheImbalance() {
        val editor = editor()
        editor.fillCorrect()
        editor.type(2, false, "amount", "50000")

        editor.check()

        assertContains(editor.result(), "7 / 8")
        assertContains(editor.stepResult(1), "4 / 4")
        assertContains(editor.stepResult(2), "3 / 4")
        assertContains(editor.stepResult(2), "Неправильна сума.")
        assertContains(editor.stepResult(2), "Суми дебету й кредиту не збігаються.")
        assertFalse(editor.visibleText().contains("Засвоєно самостійно"))
    }

    @Test
    fun aDirectPostingCannotReplaceTheTwoRequiredDocumentSteps() {
        val editor = editor()
        editor.fill(1, "2020", "1010")

        editor.check()

        assertContains(editor.result(), "3 / 8")
        assertContains(editor.stepResult(1), "3 / 4")
        assertContains(editor.stepResult(2), "0 / 4")
        assertContains(editor.result(), "AUTHOR MISSING STEP")
    }

    @Test
    fun reversedPostingContentsDoNotSwapFixedDocumentIdentities() {
        val editor = editor()
        editor.fill(1, "2020", "3030")
        editor.fill(2, "3030", "1010")

        editor.check()

        assertContains(editor.result(), "4 / 8")
        assertContains(editor.stepResult(1), "2 / 4")
        assertContains(editor.stepResult(2), "2 / 4")
    }

    @Test
    fun reversedWholeBlocksAreAcceptedWhenChronologyIsUnordered() {
        val editor = editor(linkedPostingFixture(chronology = "unordered"))
        editor.fill(1, "2020", "3030")
        editor.fill(2, "3030", "1010")

        editor.check()

        assertContains(editor.result(), "8 / 8")
        assertContains(editor.stepResult(1), "4 / 4")
        assertContains(editor.stepResult(2), "4 / 4")
    }

    @Test
    fun invalidMoneyIsMarkedOnItsOwnFieldWithoutChangingRawInputOrTheOtherStep() {
        val editor = editor()
        editor.fillCorrect()
        editor.type(2, false, "amount", "1.000,00")

        editor.check()

        assertContains(editor.result(), "7 / 8")
        assertContains(editor.stepResult(1), "4 / 4")
        assertContains(editor.stepResult(2), "Неправильний формат суми.")
        assertEquals("1.000,00", editor.input(2, false, "amount").value)
        assertEquals("true", editor.input(2, false, "amount").getAttribute("aria-invalid"))
        assertTrue(editor.input(1, false, "amount").getAttribute("aria-invalid") != "true")
    }

    @Test
    fun editingEitherStepClearsStaleOverallFeedbackAndRecheckingReplacesIt() {
        val editor = editor()
        editor.fillCorrect()
        editor.type(2, false, "amount", "50000")
        editor.check()
        assertContains(editor.result(), "7 / 8")

        editor.type(2, false, "amount", "60000")

        assertFalse(editor.visibleText().contains("7 / 8"))
        editor.check()
        assertContains(editor.result(), "8 / 8")
        assertFalse(editor.visibleText().contains("Неправильна сума."))
    }

    @Test
    fun addingAndRemovingRowsKeepsTheOtherDocumentInputAndFocusesTheNewField() {
        val editor = editor()
        editor.fillCorrect()
        editor.browser.clickButton(editor.side(2, true), "Додати рядок")

        assertTrue(js("document").activeElement === editor.input(2, true, "account", 1))
        editor.type(2, true, "account", "1010", 1)
        editor.type(2, true, "amount", "10,", 1)
        assertEquals("3030", editor.input(1, false, "account").value)
        assertEquals("60000", editor.input(1, true, "amount").value)
        editor.browser.clickButton(editor.input(2, true, "account", 1).parentElement, "Видалити рядок")
        assertEquals(1, editor.side(2, true).querySelectorAll("input[name='account']").length)
        editor.check()
        assertContains(editor.result(), "8 / 8")
    }

    @Test
    fun theAccountDirectoryUpdatesOnlyTheInvokingStepAndReturnsFocus() {
        val editor = editor()
        editor.type(1, false, "account", "9999")
        editor.browser.clickButton(editor.side(2, true), "Відкрити довідник рахунків")
        val dialog = editor.browser.dialog()

        editor.browser.clickButton(dialog, "3030 Тестове зобов’язання C")

        assertEquals("3030", editor.input(2, true, "account").value)
        assertEquals("9999", editor.input(1, false, "account").value)
        assertEquals(false, dialog.open)
        assertTrue(js("document").activeElement === editor.input(2, true, "account"))
    }

    @Test
    fun aNestedAlternativeReferenceIsAcceptedWithoutChangingTheOtherStep() {
        val data = linkedPostingFixture()
        val posting = data.exercise.specification.steps[1].posting
        val alternative = JSON.parse<dynamic>(JSON.stringify(posting.references[0]))
        alternative.rows[0].account_id = "fixture-a"
        posting.references.push(alternative)
        val editor = editor(data)
        editor.fill(1, "3030", "1010")
        editor.fill(2, "1010", "3030")

        editor.check()

        assertContains(editor.result(), "8 / 8")
        assertContains(editor.stepResult(1), "4 / 4")
        assertContains(editor.stepResult(2), "4 / 4")
    }

    private fun editor(data: dynamic = linkedPostingFixture()): LinkedPostingBrowser = LinkedPostingBrowser().also {
        page = it
        it.mount(data)
    }
}
