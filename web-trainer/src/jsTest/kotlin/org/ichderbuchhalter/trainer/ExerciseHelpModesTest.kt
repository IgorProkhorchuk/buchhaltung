package org.ichderbuchhalter.trainer

import kotlin.test.Test
import kotlin.test.assertContains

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
