package org.ichderbuchhalter.trainer

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull

class ClassificationEditorTest {
    private var browser: PostingBrowser? = null

    @AfterTest
    fun cleanup() { browser?.close() }

    @Test
    fun selectingCategoriesEarnsPartialPointsAndIdentifiesTheIncorrectItem() {
        val exercise = exercise()
        select(exercise, "Каса", "liabilities-equity")
        select(exercise, "Банк", "assets")
        exercise.clickButton(exercise.root, "Перевірити")

        assertContains(exercise.resultText(), "1 / 2")
        assertContains(exercise.resultText(), "Каса: Категорія неправильна.")
        assertEquals("true", field(exercise, "Каса").getAttribute("aria-invalid"))
        assertEquals("false", field(exercise, "Банк").getAttribute("aria-invalid"))
        assertFalse(exercise.resultText().contains("Відповідь правильна."))

        select(exercise, "Каса", "assets")
        assertEquals("", exercise.resultText())
        exercise.clickButton(exercise.root, "Перевірити")
        assertContains(exercise.resultText(), "2 / 2")
        assertContains(exercise.resultText(), "Відповідь правильна.")
    }

    @Test
    fun anEmptyAnswerIdentifiesUnansweredItemsAndClearingASelectionRemovesItsPoint() {
        val exercise = exercise()
        exercise.clickButton(exercise.root, "Перевірити")
        assertContains(exercise.resultText(), "0 / 2")
        assertContains(exercise.resultText(), "Каса: Оберіть категорію.")
        assertContains(exercise.resultText(), "Банк: Оберіть категорію.")

        select(exercise, "Каса", "assets")
        exercise.clickButton(exercise.root, "Перевірити")
        assertContains(exercise.resultText(), "1 / 2")
        select(exercise, "Каса", "")
        exercise.clickButton(exercise.root, "Перевірити")
        assertContains(exercise.resultText(), "0 / 2")
    }

    @Test
    fun changingLanguageAndRemountingPreservesAssignmentsByItemId() {
        val exercise = exercise()
        select(exercise, "Каса", "assets")
        select(exercise, "Банк", "assets")

        exercise.remount(fixture("de"))

        assertEquals("assets", field(exercise, "Kasse").value)
        assertEquals("assets", field(exercise, "Bank").value)
        exercise.clickButton(exercise.root, "Prüfen")
        assertContains(exercise.resultText(), "2 / 2")
        assertContains(exercise.resultText(), "Die Antwort ist richtig.")
    }

    private fun exercise(): PostingBrowser = PostingBrowser().also {
        browser = it
        it.mount(fixture("uk"))
    }

    private fun select(exercise: PostingBrowser, label: String, category: String) {
        val control = field(exercise, label)
        control.focus()
        control.value = category
        control.dispatchEvent(js("new Event('change', {bubbles: true})"))
    }

    private fun field(exercise: PostingBrowser, label: String): dynamic {
        val fields = exercise.root.querySelectorAll("select")
        val field = (0 until (fields.length as Int)).map { fields.item(it) }.firstOrNull {
            it.labels.item(0).querySelector("span").textContent == label
        }
        assertNotNull(field, "A category list labelled '$label' must be available")
        return field
    }

    private fun fixture(language: String): dynamic {
        val data = choiceFixture(language = language)
        data.exercise.id = "fixture-classification"
        data.exercise.specification = JSON.parse<dynamic>("""
            {
              "mode": "classification", "item_ids": ["cash", "bank"],
              "items": [
                {"id": "cash", "label": {"uk": "Каса", "de": "Kasse"}},
                {"id": "bank", "label": {"uk": "Банк", "de": "Bank"}}
              ],
              "categories": [
                {"id": "assets", "label": {"uk": "Актив", "de": "Aktiva"}},
                {"id": "liabilities-equity", "label": {"uk": "Пасив", "de": "Passiva"}}
              ],
              "reference": {"cash": "assets", "bank": "assets"},
              "scoring": {"policy": "per_item", "points": 1}
            }
        """.trimIndent())
        return data
    }
}
