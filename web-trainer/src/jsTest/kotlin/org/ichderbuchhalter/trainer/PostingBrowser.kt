package org.ichderbuchhalter.trainer

import kotlin.test.assertNotNull

/** Exercises the public JavaScript entry point without depending on Kotlin implementation classes. */
internal class PostingBrowser {
    private val document: dynamic = js("document")
    val root: dynamic = document.createElement("div")
    val session: dynamic

    init {
        installTrainer()
        val trainer: dynamic = js("globalThis.learningTrainer")
        assertNotNull(trainer, "The shared learningTrainer browser entry point must be available")
        assertNotNull(trainer.createSession, "The trainer must create an isolated in-memory learning session")
        session = trainer.createSession()
        document.body.appendChild(root)
    }

    fun mount(model: dynamic = postingFixture()) {
        session.mount(root, model)
    }

    fun remount(model: dynamic) {
        session.unmount()
        mount(model)
    }

    fun side(name: String): dynamic {
        val fieldset = root.querySelector("fieldset[aria-label='$name']")
        assertNotNull(fieldset, "The editor must provide a labelled $name column")
        return fieldset
    }

    fun input(side: String, name: String, row: Int = 0): dynamic {
        val fields = side(side).querySelectorAll("input[name='$name']")
        val field = fields.item(row)
        assertNotNull(field, "The $side column must provide $name input in row ${row + 1}")
        return field
    }

    fun type(side: String, name: String, value: String, row: Int = 0) {
        val field = input(side, name, row)
        field.focus()
        field.value = value
        field.dispatchEvent(js("new Event('input', {bubbles: true})"))
    }

    fun clickButton(container: dynamic, label: String) {
        val buttons = container.querySelectorAll("button")
        val button = (0 until (buttons.length as Int)).map { buttons.item(it) }.firstOrNull {
            it.textContent.trim() == label || it.getAttribute("aria-label") == label
        }
        assertNotNull(button, "A button labelled '$label' must be available")
        button.click()
    }

    fun dialog(): dynamic {
        val dialog = document.querySelector("dialog[open]")
        assertNotNull(dialog, "The account directory must open as a dialog")
        return dialog
    }

    fun resultText(): String {
        val result = root.querySelector("[role='status']")
        assertNotNull(result, "Checking must provide an accessible result announced to the learner")
        return result.textContent as String
    }

    fun choice(label: String): dynamic {
        val controls = root.querySelectorAll("input[type='radio'], input[type='checkbox']")
        val control = (0 until (controls.length as Int)).map { controls.item(it) }.firstOrNull { field ->
            val labels = field.labels
            field.getAttribute("aria-label") == label || (0 until (labels.length as Int)).any {
                labels.item(it).textContent.trim() == label
            }
        }
        assertNotNull(control, "A radio button or checkbox labelled '$label' must be available")
        return control
    }

    fun close() {
        session.unmount()
        root.remove()
    }
}
