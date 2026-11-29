package org.ichderbuchhalter.trainer

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class LearningSessionTest {
    private val browsers = mutableListOf<PostingBrowser>()

    private fun editor(): PostingBrowser = PostingBrowser().also {
        browsers += it
        it.mount()
    }

    @AfterTest
    fun cleanup() {
        browsers.forEach { it.close() }
        browsers.clear()
    }

    @Test
    fun languageChangeAndComponentRecreationKeepUnfinishedInputAndRows() {
        val editor = editor()
        editor.type("Дебет", "account", "9999")
        editor.type("Дебет", "amount", "10,")
        editor.clickButton(editor.side("Кредит"), "Додати рядок")
        editor.type("Кредит", "account", "3030", row = 1)

        editor.remount(postingFixture(language = "de"))

        assertEquals("9999", editor.input("Soll", "account").value)
        assertEquals("10,", editor.input("Soll", "amount").value)
        assertEquals("3030", editor.input("Haben", "account", row = 1).value)
        assertEquals(2, editor.side("Haben").querySelectorAll("input[name='account']").length)

        editor.remount(postingFixture())
        assertEquals("10,", editor.input("Дебет", "amount").value)
    }

    @Test
    fun trackExerciseAndVersionKeepSeparateDraftsWithinTheSameSession() {
        val editor = editor()
        editor.type("Дебет", "account", "1010")
        editor.remount(postingFixture(version = 2))
        assertEquals("", editor.input("Дебет", "account").value)
        editor.type("Дебет", "account", "2020")

        editor.remount(postingFixture(exerciseId = "another-exercise"))
        assertEquals("", editor.input("Дебет", "account").value)

        val otherTrack = postingFixture()
        otherTrack.track_id = "UA"
        editor.remount(otherTrack)
        assertEquals("", editor.input("Дебет", "account").value)

        editor.remount(postingFixture())
        assertEquals("1010", editor.input("Дебет", "account").value)
        editor.remount(postingFixture(version = 2))
        assertEquals("2020", editor.input("Дебет", "account").value)
    }

    @Test
    fun aNewLearningSessionDoesNotRestoreGuestAnswersFromBrowserStorage() {
        val localBefore = js("JSON.stringify(localStorage)") as String
        val sessionBefore = js("JSON.stringify(sessionStorage)") as String
        val original = editor()
        original.type("Дебет", "account", "1010")
        original.type("Дебет", "amount", "1234")

        val fresh = editor()

        assertEquals("", fresh.input("Дебет", "account").value)
        assertEquals("", fresh.input("Дебет", "amount").value)
        assertEquals(localBefore, js("JSON.stringify(localStorage)") as String)
        assertEquals(sessionBefore, js("JSON.stringify(sessionStorage)") as String)
    }
}
