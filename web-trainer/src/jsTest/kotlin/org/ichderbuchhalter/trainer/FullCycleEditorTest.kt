package org.ichderbuchhalter.trainer

import kotlin.js.Promise
import kotlin.test.*

class FullCycleEditorTest {
    private var browser: PostingBrowser? = null

    @AfterTest
    fun cleanup() { browser?.close() }

    @Test
    fun fourAccessibleStagesHaveOneCheckActionAndAnEmptyAnswerKeepsTheReferenceMaximum() {
        val editor = editor()
        for (index in 1..4) assertNotNull(editor.stage(index))
        val buttons = editor.root.querySelectorAll("button")
        assertEquals(1, (0 until (buttons.length as Int)).count { buttons.item(it).textContent.trim() == "Перевірити" })

        editor.check()

        assertContains(editor.result(), "0 / 23")
        listOf("0 / 3", "0 / 8", "0 / 9", "0 / 3").forEachIndexed { index, score ->
            assertContains(editor.stageResult(index + 1), score)
        }
        assertEquals("polite", editor.summary().getAttribute("aria-live"))
    }

    @Test
    fun completingAllFourStagesEarnsFullPointsAndIndependentMastery() {
        val editor = editor()
        editor.fillCorrect()
        editor.check()

        assertContains(editor.result(), "23 / 23")
        listOf("3 / 3", "8 / 8", "9 / 9", "3 / 3").forEachIndexed { index, score ->
            assertContains(editor.stageResult(index + 1), score)
        }
        assertContains(editor.visible(), "Засвоєно самостійно")
    }

    @Test
    fun equivalentMoneyFormatsAreAcceptedInOpeningPostingClosingAndFinalFields() {
        val editor = editor()
        editor.fillCorrect()
        editor.type(editor.amount(1, "1010"), "1 000,00 EUR")
        editor.type(editor.posting(1, false, "amount"), "€200,00")
        editor.type(editor.turnover("1010", false), "100.00")
        editor.type(editor.amount(4, "1010"), "900,00 €")
        editor.check()

        assertContains(editor.result(), "23 / 23")
    }

    @Test
    fun aWrongClosingAmountOnlyLosesItsOwnPointWhileTheCanonicalFinalBalanceStillCounts() {
        val editor = editor()
        editor.fillCorrect()
        editor.type(editor.amount(3, "1010"), "80000")
        editor.check()

        assertContains(editor.result(), "22 / 23")
        assertContains(editor.stageResult(3), "8 / 9")
        assertContains(editor.stageResult(4), "3 / 3")
        assertContains(editor.stageResult(3), "AUTHOR AMOUNT")
        assertFalse(editor.visible().contains("Засвоєно самостійно"))
    }

    @Test
    fun invalidMoneyIsMarkedLocallyAndRawTextIsNotRewritten() {
        val editor = editor()
        editor.fillCorrect()
        val field = editor.turnover("1010", false)
        editor.type(field, "1.000,00")
        editor.check()

        assertContains(editor.result(), "22 / 23")
        assertEquals("1.000,00", field.value)
        assertEquals("true", field.getAttribute("aria-invalid"))
        assertTrue(editor.amount(1, "1010").getAttribute("aria-invalid") != "true")
        assertContains(editor.stageResult(3), "Неправильний формат суми.")
    }

    @Test
    fun editingAnyStageClearsStaleResultsAndMasteryBeforeRechecking() {
        val editor = editor()
        editor.fillCorrect()
        editor.check()
        assertContains(editor.result(), "23 / 23")

        editor.type(editor.amount(1, "1010"), "10,")

        assertFalse(editor.visible().contains("23 / 23"))
        assertFalse(editor.visible().contains("Засвоєно самостійно"))
        editor.type(editor.amount(1, "1010"), "100000")
        editor.check()
        assertContains(editor.result(), "23 / 23")
    }

    @Test
    fun addingAndRemovingPostingRowsKeepsAllOtherStagesAndMovesFocusToAnEditableField() {
        val editor = editor()
        editor.fillCorrect()
        editor.click(editor.side(2), "Додати рядок")
        assertTrue(js("document").activeElement === editor.posting(2, false, "account", 1))
        editor.type(editor.posting(2, false, "account", 1), "3030")
        editor.type(editor.posting(2, false, "amount", 1), "10,")
        editor.click(editor.posting(2, false, "account", 1).parentElement, "Видалити рядок")

        assertTrue(js("document").activeElement === editor.posting(2, false, "account"))
        assertEquals("100000", editor.amount(1, "1010").value)
        assertEquals("90000", editor.amount(3, "1010").value)
        assertEquals("90000", editor.amount(4, "1010").value)
        editor.check()
        assertContains(editor.result(), "23 / 23")
    }

    @Test
    fun selectingAnAccountFromTheDirectoryOnlyChangesItsInvokingOperation() {
        val editor = editor()
        editor.type(editor.posting(1, false, "account"), "9999")
        editor.click(editor.side(2), "Відкрити довідник рахунків")
        val dialog = browser!!.dialog()
        editor.click(dialog, "1010 Тестовий актив A")

        assertEquals("1010", editor.posting(2, false, "account").value)
        assertEquals("9999", editor.posting(1, false, "account").value)
        assertTrue(js("document").activeElement === editor.posting(2, false, "account"))
    }

    @Test
    fun cancellingTheAccountDialogReturnsKeyboardFocusWithoutChangingTheAnswer(): Promise<Unit> = Promise.resolve(Unit).then {
        val editor = editor()
        editor.type(editor.posting(1, false, "account"), "2020")
        editor.click(editor.side(1), "Відкрити довідник рахунків")
        val dialog = browser!!.dialog()
        Promise<Unit> { resolve, _ ->
            dialog.addEventListener("close", { _: dynamic ->
                resolve(Unit)
            }, js("({once:true})"))
            dialog.requestClose()
        }.then {
            assertEquals("2020", editor.posting(1, false, "account").value)
            assertTrue(js("document").activeElement === editor.posting(1, false, "account"))
        }
    }

    @Test
    fun englishControlsOnTheUkrainianTrackAcceptHryvniaWithoutChangingTheScore() {
        val data = fullCycleFixture("en")
        data.track_id = "UA"
        val editor = editor(data)
        editor.fillCorrect()
        editor.type(editor.amount(1, "1010"), "1000,00 грн")
        editor.type(editor.amount(4, "1010"), "900,00 ₴")
        editor.check()

        assertContains(editor.result(), "Points")
        assertContains(editor.result(), "23 / 23")
        assertContains(editor.visible(), "Mastered independently")
    }

    private fun editor(data: dynamic = fullCycleFixture()): FullCycleControls {
        val page = PostingBrowser()
        browser = page
        page.mount(data)
        return FullCycleControls(page.root, data.language as String)
    }
}
