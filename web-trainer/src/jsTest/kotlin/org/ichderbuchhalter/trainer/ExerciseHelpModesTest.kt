package org.ichderbuchhalter.trainer

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

class ExerciseHelpModesTest {
    @Test
    fun choiceSupportsAuthorHints() = assertHint(choiceFixture())

    @Test
    fun matchingSupportsAuthorHints() = assertHint(matchingFixture())

    @Test
    fun balanceChangeSupportsAuthorHints() = assertHint(balanceChangeFixture())

    @Test
    fun postingSupportsAuthorHints() = assertHint(postingFixture())

    @Test
    fun classificationSupportsAuthorHints() = assertHint(classificationHelpFixture())

    @Test
    fun editingPostingRowsKeepsTheRevealedHintAndTheUnfinishedAmount() {
        val page = PostingBrowser()
        try {
            page.mount(exerciseWithHelp(postingFixture()))
            page.type("Дебет", "amount", "600,")
            page.clickButton(page.root, "Показати підказку")
            page.clickButton(page.side("Дебет"), "Додати рядок")

            assertContains(visibleExerciseText(page), "AUTHOR HINT ONE")
            assertEquals("600,", page.input("Дебет", "amount").value)
            page.clickButton(page.root, "Показати підказку")
            assertContains(visibleExerciseText(page), "AUTHOR HINT TWO")
        } finally {
            page.close()
        }
    }

    private fun assertHint(data: dynamic) {
        val page = PostingBrowser()
        try {
            page.mount(exerciseWithHelp(data))
            page.clickButton(page.root, "Показати підказку")
            assertContains(visibleExerciseText(page), "AUTHOR HINT ONE")
        } finally {
            page.close()
        }
    }
}
