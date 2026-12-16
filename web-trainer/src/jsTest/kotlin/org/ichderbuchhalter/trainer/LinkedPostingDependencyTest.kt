package org.ichderbuchhalter.trainer

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFalse

class LinkedPostingDependencyTest {
    private var page: LinkedPostingBrowser? = null

    @AfterTest
    fun cleanup() { page?.browser?.close() }

    @Test
    fun aCorrectContinuationOfAWrongAmountShowsTransferredPointsWithoutOverallMastery() {
        val editor = editor()
        editor.fillCorrect("50000")

        editor.check()

        assertContains(editor.result(), "6 / 8")
        assertContains(editor.stepResult(1), "2 / 4")
        assertContains(editor.stepResult(2), "4 / 4")
        assertContains(editor.stepResult(2), "AUTHOR CARRIED AMOUNT")
        assertContains(editor.result(), "Відповідь містить помилки")
        assertFalse(editor.visibleText().contains("Засвоєно самостійно"))
    }

    @Test
    fun aCanonicalContinuationKeepsItsPointsWithoutAFalsePropagationMessage() {
        val editor = editor()
        editor.fill(1, "3030", "1010", "50000")
        editor.fill(2, "2020", "3030")

        editor.check()

        assertContains(editor.result(), "6 / 8")
        assertContains(editor.stepResult(2), "4 / 4")
        assertFalse(editor.stepResult(2).contains("AUTHOR CARRIED AMOUNT"))
    }

    @Test
    fun noneModeDoesNotApplyDependenciesPresentInThePayload() {
        val data = linkedPostingFixture(followThrough = true)
        data.exercise.specification.follow_through = "none"
        val editor = editor(data)
        editor.fillCorrect("50000")

        editor.check()

        assertContains(editor.result(), "4 / 8")
        assertContains(editor.stepResult(2), "2 / 4")
        assertFalse(editor.stepResult(2).contains("AUTHOR CARRIED AMOUNT"))
    }

    @Test
    fun nestedArithmeticAndExplicitRoundingReachTheCoreThroughTheBrowserDecoder() {
        val data = linkedPostingFixture()
        setLinkedDependency(data, """
            {"op":"round","scale":2,"rounding":"half_up","args":[
              {"op":"divide","scale":8,"rounding":"half_up","args":[
                {"op":"multiply","args":[
                  {"step_amount":{"step_id":"cash-out","reference_row":0}},{"constant":"0.19"}
                ]},{"constant":"3"}
              ]}
            ]}
        """.trimIndent())
        for (row in 0..1) data.exercise.specification.steps[1].posting.references[0].rows[row].amount = "38.00"
        val editor = editor(data)
        editor.fill(1, "3030", "1010", "50000")
        editor.fill(2, "2020", "3030", "31,67")

        editor.check()

        assertContains(editor.result(), "6 / 8")
        assertContains(editor.stepResult(2), "4 / 4")
        assertContains(editor.stepResult(2), "AUTHOR CARRIED AMOUNT")
    }

    @Test
    fun anUnfinishedSourcePreservesTheCanonicalContinuationAndExplainsTheMissingAmount() {
        val editor = editor()
        editor.fillCorrect()
        editor.type(1, false, "amount", "10,")
        editor.type(1, true, "amount", "50000")

        editor.check()

        assertContains(editor.result(), "6 / 8")
        assertContains(editor.stepResult(2), "4 / 4")
        assertContains(editor.stepResult(2), "AUTHOR MISSING AMOUNT")
        assertFalse(editor.stepResult(2).contains("AUTHOR CARRIED AMOUNT"))
    }

    @Test
    fun aSubmittedZeroDivisorShowsTheAuthoredWarningWhileCanonicalScoringStillWorks() {
        val data = linkedPostingFixture()
        setLinkedDependency(data, """
            {"op":"divide","scale":2,"rounding":"half_up","args":[
              {"constant":"100"},{"op":"subtract","args":[
                {"step_amount":{"step_id":"cash-out","reference_row":0}},{"constant":"500"}
              ]}
            ]}
        """.trimIndent())
        for (row in 0..1) data.exercise.specification.steps[1].posting.references[0].rows[row].amount = "1.00"
        val editor = editor(data)
        editor.fill(1, "3030", "1010", "50000")
        editor.fill(2, "2020", "3030", "100")

        editor.check()

        assertContains(editor.result(), "6 / 8")
        assertContains(editor.stepResult(2), "4 / 4")
        assertContains(editor.stepResult(2), "AUTHOR ZERO DIVISOR")
        assertFalse(editor.stepResult(2).contains("AUTHOR CARRIED AMOUNT"))
    }

    @Test
    fun germanFeedbackUsesTheAuthoredPropagationMessageWithTheSameScoring() {
        val editor = editor(linkedPostingFixture(language = "de", followThrough = true))
        editor.fillCorrect("50000")

        editor.check()

        assertContains(editor.result(), "Punkte")
        assertContains(editor.result(), "6 / 8")
        assertContains(editor.stepResult(2), "AUTOR FOLGEFEHLER")
        assertFalse(editor.visibleText().contains("AUTHOR CARRIED AMOUNT"))
        assertFalse(editor.visibleText().contains("Неправильна сума."))
    }

    @Test
    fun additionUsesTheSubmittedAmountAndAnExactDecimalConstant() {
        val data = linkedPostingFixture()
        setLinkedDependency(data, """
            {"op":"add","args":[
              {"step_amount":{"step_id":"cash-out","reference_row":0}},{"constant":"100.00"}
            ]}
        """.trimIndent())
        for (row in 0..1) data.exercise.specification.steps[1].posting.references[0].rows[row].amount = "700.00"
        val editor = editor(data)
        editor.fill(1, "3030", "1010", "50000")
        editor.fill(2, "2020", "3030", "60000")

        editor.check()

        assertContains(editor.result(), "6 / 8")
        assertContains(editor.stepResult(2), "4 / 4")
        assertContains(editor.stepResult(2), "AUTHOR CARRIED AMOUNT")
    }

    @Test
    fun anExplicitNestedToleranceAppliesToTheDerivedReference() {
        val data = linkedPostingFixture(followThrough = true)
        data.exercise.specification.steps[1].posting.numeric_policy = JSON.parse<dynamic>("""
            {"rounding":"half_up","scale":2,"round_at":"final","tolerance":"0.01"}
        """.trimIndent())
        val editor = editor(data)
        editor.fill(1, "3030", "1010", "50000")
        editor.fill(2, "2020", "3030", "49999")

        editor.check()

        assertContains(editor.result(), "6 / 8")
        assertContains(editor.stepResult(2), "4 / 4")
        assertContains(editor.stepResult(2), "AUTHOR CARRIED AMOUNT")
    }

    @Test
    fun aggregateRowsSupplyTheirCombinedAmountToTheNextStep() {
        val data = linkedPostingFixture(followThrough = true)
        data.exercise.specification.steps[0].posting.duplicate_policy = "aggregate"
        val editor = editor(data)
        editor.fill(1, "3030", "1010", "50000")
        editor.type(1, false, "amount", "25000")
        editor.browser.clickButton(editor.side(1), "Додати рядок")
        editor.type(1, false, "account", "3030", 1)
        editor.type(1, false, "amount", "25000", 1)
        editor.fill(2, "2020", "3030", "50000")

        editor.check()

        assertContains(editor.result(), "6 / 8")
        assertContains(editor.stepResult(2), "4 / 4")
        assertContains(editor.stepResult(2), "AUTHOR CARRIED AMOUNT")
    }

    private fun editor(data: dynamic = linkedPostingFixture(followThrough = true)): LinkedPostingBrowser =
        LinkedPostingBrowser().also {
            page = it
            it.mount(data)
        }
}
