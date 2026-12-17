package org.ichderbuchhalter.trainer

import kotlin.test.*

class CalculationFeedbackTest {
    private var browser: PostingBrowser? = null

    @AfterTest
    fun cleanup() { browser?.close() }

    @Test
    fun consistentContinuationShowsTheLocalizedSourceWithoutRepairingTheEarlierScore() {
        val editor = editor()
        editor.type("discount", "9000")
        editor.type("payable", "91000")
        editor.check()

        assertContains(editor.result(), "1 / 2")
        assertContains(editor.feedback("payable"), "AUTHOR CARRIED")
        assertContains(editor.feedback("payable"), "Знижка")
        assertContains(editor.feedback("discount"), "AUTHOR AMOUNT ERROR")
        assertFalse(editor.visible().contains("Засвоєно самостійно"))
    }

    @Test
    fun canonicalContinuationDoesNotClaimTransferCreditFromAnEarlierWrongAmount() {
        val editor = editor()
        editor.type("discount", "9000")
        editor.type("payable", "90000")
        editor.check()

        assertContains(editor.result(), "1 / 2")
        assertFalse(editor.feedback("payable").contains("AUTHOR CARRIED"))
    }

    @Test
    fun aLongerDependencyChainExplainsTheRootFieldInTheLearnersLanguage() {
        val data = calculationFixture(decimal = true)
        data.exercise.specification.fields[2].reference = "90.000"
        data.exercise.specification.fields[2].formula = JSON.parse<dynamic>("""{"op":"multiply","args":[{"answer":"payable"},{"parameter":"rate"}]}""")
        val editor = editor(data)
        editor.type("discount", "9000")
        editor.type("payable", "91000")
        editor.type("ratio", "91")
        editor.check()

        assertContains(editor.result(), "2 / 3")
        assertContains(editor.feedback("ratio"), "AUTHOR CARRIED")
        assertContains(editor.feedback("ratio"), "Знижка")
    }

    @Test
    fun nonePolicyRejectsTheSameSubmittedContinuation() {
        val data = calculationFixture()
        data.exercise.specification.follow_through = "none"
        val editor = editor(data)
        editor.type("discount", "9000")
        editor.type("payable", "91000")
        editor.check()

        assertContains(editor.result(), "0 / 2")
        assertFalse(editor.visible().contains("AUTHOR CARRIED"))
    }

    @Test
    fun missingDependencyIsExplainedWithoutInventingZeroOrDisablingCanonicalCredit() {
        val editor = editor()
        editor.type("payable", "100000")
        editor.check()
        assertContains(editor.result(), "0 / 2")
        assertContains(editor.feedback("payable"), "AUTHOR UNAVAILABLE")

        editor.type("payable", "90000")
        editor.check()
        assertContains(editor.result(), "1 / 2")
        assertContains(editor.feedback("payable"), "AUTHOR UNAVAILABLE")
        assertEquals("", editor.field("discount").value)
    }

    @Test
    fun explicitOneCentToleranceIsPassedToTheChecker() {
        val data = calculationFixture()
        data.exercise.specification.numeric_policy = JSON.parse<dynamic>("""
            {"rounding":"half_up","scale":2,"round_at":"final","tolerance":"0.01"}
        """.trimIndent())
        val editor = editor(data)
        editor.type("discount", "10000")
        editor.type("payable", "900,01")
        editor.check()

        assertContains(editor.result(), "2 / 2")
    }

    @Test
    fun submittedDivisionByZeroShowsAnExplanationAndKeepsCanonicalCredit() {
        val data = calculationFixture()
        val fields = data.exercise.specification.fields
        fields[0].reference = "2.00"
        fields[0].formula = JSON.parse<dynamic>("""{"constant":"2.00"}""")
        fields[1].reference = "0.50"
        fields[1].formula = JSON.parse<dynamic>("""{"op":"divide","args":[{"constant":"1.00"},{"answer":"discount"}],"scale":2,"rounding":"half_up"}""")
        val editor = editor(data)
        editor.type("discount", "0")
        editor.type("payable", "50")
        editor.check()

        assertContains(editor.result(), "1 / 2")
        assertContains(editor.feedback("payable"), "нуль")
        assertFalse(editor.visible().contains("Засвоєно самостійно"))
    }

    private fun editor(data: dynamic = calculationFixture()): CalculationControls {
        val page = PostingBrowser()
        browser = page
        page.mount(data)
        return CalculationControls(page.root, data.language as String)
    }
}
