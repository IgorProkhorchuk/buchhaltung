package org.ichderbuchhalter.trainer

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFalse

class ExerciseCorrectnessTest {
    private var browser: PostingBrowser? = null

    @AfterTest
    fun cleanup() { browser?.close() }

    @Test
    fun fullPointsWithExtraRowsExplicitlyReportErrorsWithoutMastery() {
        val page = pageWithExtraRows()

        page.clickButton(page.root, "Перевірити")

        assertContains(page.resultText(), "4 / 4")
        assertContains(page.resultText(), "Зайвий рядок.")
        assertFalse(page.resultText().contains("Проведення правильне."))
        assertNoMastery(page)
        assertContains(page.resultText(), "Відповідь містить помилки")
    }

    @Test
    fun removingExtraRowsAndCheckingAgainShowsCorrectnessAndIndependentMastery() {
        val page = pageWithExtraRows()
        page.clickButton(page.root, "Перевірити")
        assertContains(page.resultText(), "4 / 4")
        assertNoMastery(page)

        removeExtraRows(page)

        assertFalse(visibleExerciseText(page).contains("4 / 4"))
        assertFalse(visibleExerciseText(page).contains("Відповідь містить помилки"))
        assertNoMastery(page)
        page.clickButton(page.root, "Перевірити")

        assertContains(page.resultText(), "4 / 4")
        assertContains(page.resultText(), "Проведення правильне.")
        assertContains(visibleExerciseText(page), "Засвоєно самостійно")
        assertFalse(page.resultText().contains("Відповідь містить помилки"))
        assertFalse(page.resultText().contains("Зайвий рядок."))
        assertFalse(visibleExerciseText(page).contains("Виконано з підказкою"))
    }

    @Test
    fun correctingExtraRowsAfterAHintKeepsFullPointsButShowsAssistedMastery() {
        val page = pageWithExtraRows()
        page.clickButton(page.root, "Показати підказку")
        page.clickButton(page.root, "Перевірити")
        assertContains(page.resultText(), "4 / 4")
        assertNoMastery(page)

        removeExtraRows(page)
        page.clickButton(page.root, "Перевірити")

        assertContains(page.resultText(), "4 / 4")
        assertContains(page.resultText(), "Проведення правильне.")
        assertContains(visibleExerciseText(page), "Виконано з підказкою")
        assertFalse(visibleExerciseText(page).contains("Засвоєно самостійно"))
        assertFalse(page.resultText().contains("Відповідь містить помилки"))
        assertFalse(page.resultText().contains("Зайвий рядок."))
    }

    private fun pageWithExtraRows(): PostingBrowser = PostingBrowser().also { page ->
        browser = page
        val data = exerciseWithHelp(postingFixture())
        data.exercise.specification.allowed_account_ids = arrayOf("fixture-a", "fixture-b", "fixture-c")
        // Keep the built-in extra-row explanation observable alongside the overall status.
        data.exercise.feedback = js("({})")
        page.mount(data)
        page.type("Дебет", "account", "1010")
        page.type("Кредит", "account", "2020")
        listOf("Дебет", "Кредит").forEach { side ->
            page.type(side, "amount", "60000")
            page.clickButton(page.side(side), "Додати рядок")
            page.type(side, "account", "3030", row = 1)
            page.type(side, "amount", "1000", row = 1)
        }
    }

    private fun removeExtraRows(page: PostingBrowser) {
        listOf("Дебет", "Кредит").forEach { side ->
            val row = page.input(side, "account", row = 1).parentElement
            page.clickButton(row, "Видалити рядок")
        }
    }

    private fun assertNoMastery(page: PostingBrowser) {
        assertFalse(visibleExerciseText(page).contains("Засвоєно самостійно"))
        assertFalse(visibleExerciseText(page).contains("Виконано з підказкою"))
    }
}
