package org.ichderbuchhalter.trainer

import kotlin.test.*

class CalculationEditorTest {
    private var browser: PostingBrowser? = null

    @AfterTest
    fun cleanup() { browser?.close() }

    @Test
    fun numericOnlyExerciseHasLabelledEmptyFieldsAndOneOverallCheckWithoutAccounts() {
        val editor = editor()
        assertEquals("", editor.field("discount").value)
        assertEquals("", editor.field("payable").value)
        assertEquals(1, countButtons(editor, "Перевірити"))
        assertEquals(0, countButtons(editor, "Відкрити довідник рахунків"))
        assertEquals("decimal", editor.field("discount").inputMode)

        editor.check()

        assertContains(editor.result(), "0 / 2")
        assertEquals("polite", editor.status().getAttribute("aria-live"))
    }

    @Test
    fun correctMoneyFieldsEarnFullPointsAndIndependentMastery() {
        val editor = editor()
        editor.fillCorrect()
        editor.check()

        assertContains(editor.result(), "2 / 2")
        assertContains(editor.visible(), "Засвоєно самостійно")
    }

    @Test
    fun equivalentMoneyFormatsAreAcceptedWithoutRewritingTheDraft() {
        val editor = editor()
        editor.type("discount", "100,00 €")
        editor.type("payable", "900.00 EUR")
        editor.check()

        assertContains(editor.result(), "2 / 2")
        assertEquals("100,00 €", editor.field("discount").value)
        assertEquals("900.00 EUR", editor.field("payable").value)
    }

    @Test
    fun signedMoneyIsAcceptedForNegativeCalculationResults() {
        val data = calculationFixture()
        data.exercise.specification.fields[0].reference = "-100.00"
        data.exercise.specification.fields[0].formula = JSON.parse<dynamic>("""{"constant":"-100.00"}""")
        data.exercise.specification.fields[1].reference = "1100.00"
        val editor = editor(data)
        editor.type("discount", "-100,00 €")
        editor.type("payable", "110000")
        editor.check()

        assertContains(editor.result(), "2 / 2")
        assertTrue(editor.field("discount").getAttribute("aria-invalid") != "true")
        assertEquals("-100,00 €", editor.field("discount").value)
    }

    @Test
    fun wrongAnswerLosesOnlyItsPointAndGetsAssociatedAuthorFeedback() {
        val editor = editor()
        editor.fillCorrect()
        editor.type("payable", "80000")
        editor.check()

        assertContains(editor.result(), "1 / 2")
        assertContains(editor.feedback("payable"), "AUTHOR AMOUNT ERROR")
        assertFalse(editor.visible().contains("Засвоєно самостійно"))
    }

    @Test
    fun invalidMoneyIsMarkedLocallyAndKeptAsEntered() {
        val editor = editor()
        editor.fillCorrect()
        editor.type("discount", "1.000,00")
        editor.check()

        assertContains(editor.result(), "1 / 2")
        assertEquals("true", editor.field("discount").getAttribute("aria-invalid"))
        assertTrue(editor.field("payable").getAttribute("aria-invalid") != "true")
        assertEquals("1.000,00", editor.field("discount").value)
        assertTrue(editor.feedback("discount").isNotBlank())
    }

    @Test
    fun editingClearsStaleScoresInvalidMarkersAndMasteryBeforeRechecking() {
        val editor = editor()
        editor.type("discount", "bad")
        editor.check()
        assertEquals("true", editor.field("discount").getAttribute("aria-invalid"))
        editor.fillCorrect()
        assertTrue(editor.field("discount").getAttribute("aria-invalid") != "true")
        editor.check()
        assertContains(editor.visible(), "Засвоєно самостійно")

        editor.type("payable", "90,")

        assertFalse(editor.visible().contains("2 / 2"))
        assertFalse(editor.visible().contains("Засвоєно самостійно"))
        assertEquals("90,", editor.field("payable").value)
    }

    @Test
    fun decimalFieldUsesOrdinarySignedNumbersRatherThanImplicitCents() {
        val editor = editor(calculationFixture(decimal = true))
        editor.fillCorrect()
        editor.type("ratio", "-0,125")
        editor.check()
        assertContains(editor.result(), "3 / 3")
        editor.type("ratio", "-125")
        editor.check()
        assertContains(editor.result(), "2 / 3")
        assertEquals("-125", editor.field("ratio").value)
    }

    @Test
    fun decimalPrecisionIsNotSilentlyRoundedIntoACorrectAnswer() {
        val editor = editor(calculationFixture(decimal = true))
        editor.fillCorrect()
        editor.type("ratio", "-0.1259")
        editor.check()

        assertContains(editor.result(), "2 / 3")
        assertEquals("true", editor.field("ratio").getAttribute("aria-invalid"))
        assertEquals("-0.1259", editor.field("ratio").value)
    }

    @Test
    fun englishLabelsOnTheUkrainianTrackAcceptHryvniaWithoutConvertingAmounts() {
        val data = calculationFixture("en")
        data.track_id = "UA"
        val editor = editor(data)
        editor.type("discount", "100,00 грн")
        editor.type("payable", "900,00 ₴")
        editor.check()

        assertContains(editor.result(), "2 / 2")
        assertContains(editor.visible(), "Mastered independently")
    }

    private fun countButtons(editor: CalculationControls, label: String): Int {
        val buttons = editor.root.querySelectorAll("button")
        return (0 until (buttons.length as Int)).count {
            buttons.item(it).textContent.trim() == label || buttons.item(it).getAttribute("aria-label") == label
        }
    }

    private fun editor(data: dynamic = calculationFixture()): CalculationControls {
        val page = PostingBrowser()
        browser = page
        page.mount(data)
        return CalculationControls(page.root, data.language as String)
    }
}
