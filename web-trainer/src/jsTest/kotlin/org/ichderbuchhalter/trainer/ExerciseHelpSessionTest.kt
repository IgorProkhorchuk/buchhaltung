package org.ichderbuchhalter.trainer

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class ExerciseHelpSessionTest {
    private var browser: PostingBrowser? = null

    @AfterTest
    fun cleanup() { browser?.close() }

    @Test
    fun changingLanguageRestoresOnlyTheRevealedHintsWithTheExistingAnswer() {
        val page = page()
        page.choice("Варіант А").click()
        page.clickButton(page.root, "Показати підказку")

        page.remount(exerciseWithHelp(choiceFixture(language = "de")))

        assertEquals(true, page.choice("Antwort A").checked)
        assertContains(visibleExerciseText(page), "AUTOR HINWEIS EINS")
        assertFalse(visibleExerciseText(page).contains("AUTOR HINWEIS ZWEI"))
        assertFalse(visibleExerciseText(page).contains("AUTHOR HINT ONE"))
        page.clickButton(page.root, "Hinweis anzeigen")
        assertContains(visibleExerciseText(page), "AUTOR HINWEIS ZWEI")
        page.remount(exerciseWithHelp())
        page.clickButton(page.root, "Перевірити")
        assertContains(page.resultText(), "1 / 1")
        assertContains(visibleExerciseText(page), "Виконано з підказкою")
    }

    @Test
    fun aPreviousCheckUnlocksTheSolutionAfterRemountingAndTheRevealedSolutionIsTranslated() {
        val page = page()
        page.choice("Варіант Б").click()
        page.clickButton(page.root, "Перевірити")
        page.remount(exerciseWithHelp(choiceFixture(language = "de")))
        page.clickButton(page.root, "Lösung anzeigen")
        assertContains(visibleExerciseText(page), "AUTOR LÖSUNG")
        assertEquals(true, page.choice("Antwort B").checked)

        page.remount(exerciseWithHelp())

        assertContains(visibleExerciseText(page), "AUTHOR SOLUTION")
        assertFalse(visibleExerciseText(page).contains("AUTOR LÖSUNG"))
        page.choice("Варіант А").click()
        page.clickButton(page.root, "Перевірити")
        assertContains(page.resultText(), "1 / 1")
        assertContains(visibleExerciseText(page), "Виконано з підказкою")
    }

    @Test
    fun helpFromAnotherExerciseDoesNotAffectIndependentMastery() {
        val page = page()
        page.clickButton(page.root, "Показати підказку")
        val other = exerciseWithHelp()
        other.exercise.id = "another-exercise"

        page.remount(other)

        assertFalse(visibleExerciseText(page).contains("AUTHOR HINT ONE"))
        page.choice("Варіант А").click()
        page.clickButton(page.root, "Перевірити")
        assertContains(visibleExerciseText(page), "Засвоєно самостійно")
        assertFalse(visibleExerciseText(page).contains("Виконано з підказкою"))
    }

    @Test
    fun aNewRevisionStartsWithoutHelpWhileReturningToTheOldRevisionRestoresIt() {
        val original = exerciseWithHelp()
        original.exercise.revision = "revision-one"
        val page = page(original)
        page.clickButton(page.root, "Показати підказку")
        val updated = exerciseWithHelp()
        updated.exercise.revision = "revision-two"

        page.remount(updated)

        assertFalse(visibleExerciseText(page).contains("AUTHOR HINT ONE"))
        page.choice("Варіант А").click()
        page.clickButton(page.root, "Перевірити")
        assertContains(visibleExerciseText(page), "Засвоєно самостійно")
        page.remount(original)
        assertContains(visibleExerciseText(page), "AUTHOR HINT ONE")
    }

    @Test
    fun aFreshGuestSessionDoesNotInheritThePreviousSessionsHelp() {
        val previous = page()
        previous.clickButton(previous.root, "Показати підказку")
        previous.close()
        browser = null
        val fresh = page()

        assertFalse(visibleExerciseText(fresh).contains("AUTHOR HINT ONE"))
        fresh.choice("Варіант А").click()
        fresh.clickButton(fresh.root, "Перевірити")
        assertContains(visibleExerciseText(fresh), "Засвоєно самостійно")
    }

    private fun page(data: dynamic = exerciseWithHelp()): PostingBrowser = PostingBrowser().also {
        browser = it
        it.mount(data)
    }
}
