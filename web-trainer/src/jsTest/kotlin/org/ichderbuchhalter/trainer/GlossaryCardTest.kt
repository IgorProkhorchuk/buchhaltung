package org.ichderbuchhalter.trainer

import kotlin.js.Promise
import kotlin.test.*

class GlossaryCardTest {
    private var browser: GlossaryBrowser? = null

    @AfterTest
    fun cleanup() { browser?.close() }

    @Test
    fun ukrainianCardShowsTheOriginalGermanTermDefinitionExampleAndSystemDifference() {
        val page = page()
        val card = page.open()

        val text = card.innerText as String
        listOf("Кошти в дорозі", "Geldtransit", "UK-DEFINITION", "UK-EXAMPLE", "UK-DIFFERENCE")
            .forEach { assertContains(text, it) }
        assertFalse(text.contains("DE-DEFINITION"))
        assertFalse(text.contains("DE-EXAMPLE"))
        assertFalse(text.contains("DE-DIFFERENCE"))
    }

    @Test
    fun germanPageSelectsGermanDefinitionsExamplesAndWarnings() {
        val page = page("de")
        val text = page.open().innerText as String

        listOf("Geldtransit", "DE-DEFINITION", "DE-EXAMPLE", "DE-DIFFERENCE").forEach { assertContains(text, it) }
        assertFalse(text.contains("UK-DEFINITION"))
        assertFalse(text.contains("UK-DIFFERENCE"))
    }

    @Test
    fun anExactEquivalentDoesNotShowADifferenceWarning() {
        val page = page(transform = { it.terms[0].no_exact_equivalent = false })
        val text = page.open().innerText as String

        assertContains(text, "UK-DEFINITION")
        assertFalse(text.contains("UK-DIFFERENCE"))
    }

    @Test
    fun aFocusableTermOpensALabelledModalAndTheCloseButtonReturnsFocus(): Promise<Unit> {
        val page = page()
        page.link.focus()
        assertTrue(js("document.activeElement") === page.link)
        assertEquals("A", page.link.tagName)
        assertTrue((page.link.tabIndex as Int) >= 0)
        val card = page.open()
        val name = card.getAttribute("aria-label") as String?
            ?: (card.getAttribute("aria-labelledby") as String?)?.split(" ")?.joinToString(" ") {
                js("document").getElementById(it).textContent as String
            }
        assertFalse(name.isNullOrBlank(), "The modal must have an accessible name")
        assertTrue(card.matches(":modal") as Boolean)
        assertTrue(card.contains(js("document.activeElement")) as Boolean)

        return page.dismiss { page.page.clickButton(it, "Закрити") }.then {
            assertNull(js("document.querySelector('dialog[open]')"))
            assertTrue(js("document.activeElement") === page.link)
        }
    }

    @Test
    fun aNativeCloseRequestDismissesTheCardAndReturnsFocus(): Promise<Unit> {
        val page = page()
        page.open()
        // requestClose exercises the native cancel/close lifecycle used by Escape, without a synthetic key handler.
        return page.dismiss().then {
            assertNull(js("document.querySelector('dialog[open]')"))
            assertTrue(js("document.activeElement") === page.link)
        }
    }

    @Test
    fun authorTextIsDisplayedLiterallyWithoutCreatingExecutableMarkup() {
        val literal = "<img src=x onerror='window.glossaryInjected=true'>"
        val page = page(transform = { it.terms[0].definitions.uk = literal })
        val card = page.open()

        assertContains(card.textContent as String, literal)
        assertNull(card.querySelector("img"))
    }

    private fun page(language: String = "uk", transform: (dynamic) -> Unit = {}): GlossaryBrowser =
        GlossaryBrowser(language, transform).also { browser = it }
}
