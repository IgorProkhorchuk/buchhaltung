package org.ichderbuchhalter.trainer

import kotlin.test.assertNotNull
import kotlin.test.assertNull

internal class MatchingBrowser(reuseRight: Boolean = false) {
    val browser = PostingBrowser()

    init {
        val failure = runCatching { browser.mount(matchingFixture(reuseRight = reuseRight)) }.exceptionOrNull()
        if (failure != null) browser.close()
        assertNull(failure, "The public trainer entry point must mount a Type 1 matching exercise")
    }

    fun select(label: String, rightId: String) {
        val control = field(label)
        control.focus()
        control.value = rightId
        control.dispatchEvent(js("new Event('change', {bubbles: true})"))
    }

    fun field(label: String): dynamic {
        val fields = browser.root.querySelectorAll("select")
        val control = (0 until (fields.length as Int)).map { fields.item(it) }.firstOrNull { field ->
            val labels = field.labels
            field.getAttribute("aria-label") == label || (0 until (labels.length as Int)).any {
                labels.item(it).querySelector("span").textContent == label
            }
        }
        assertNotNull(control, "A keyboard-accessible matching list labelled '$label' must be available")
        return control
    }

    fun check(label: String = "Перевірити") = browser.clickButton(browser.root, label)
    fun result(): String = browser.resultText()
    fun close() = browser.close()
}

internal fun matchingFixture(language: String = "uk", reuseRight: Boolean = false): dynamic {
    val data = choiceFixture(language = language)
    data.exercise.id = "fixture-matching"
    data.exercise.specification = JSON.parse<dynamic>("""
        {
          "mode": "matching", "reuse_right": $reuseRight,
          "left": [
            {"id": "a", "label": {"uk": "Термін A", "de": "Begriff A"}},
            {"id": "b", "label": {"uk": "Термін B", "de": "Begriff B"}}
          ],
          "right": [
            {"id": "x", "label": {"uk": "Визначення X", "de": "Definition X"}},
            {"id": "y", "label": {"uk": "Визначення Y", "de": "Definition Y"}}
          ],
          "reference": {"a": "x", "b": "${if (reuseRight) "x" else "y"}"},
          "scoring": {"policy": "per_item", "points": 1}
        }
    """.trimIndent())
    return data
}
