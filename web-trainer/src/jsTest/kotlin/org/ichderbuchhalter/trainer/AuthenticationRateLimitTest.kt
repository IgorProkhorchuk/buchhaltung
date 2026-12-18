package org.ichderbuchhalter.trainer

import kotlin.js.Promise
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Execute the backend's real auth.js in Chromium, stubbing only the HTTP response boundary. */
class AuthenticationRateLimitTest {
    private val document: dynamic = js("document")
    private val window: dynamic = js("window")
    private val originalFetch: dynamic = window.fetch
    private val initialUrl = window.location.href as String
    private val form: dynamic = document.createElement("form")
    private val script: dynamic = document.createElement("script")
    private var submitted: dynamic = null
    private var destination: String? = null

    @AfterTest
    fun restoreBrowser() {
        window.fetch = originalFetch
        form.remove()
        script.remove()
    }

    @Test
    fun aLimitedLoginDisplaysTheUkrainianRateLimitMessage(): Promise<Unit> =
        limitedLogin("uk", "Забагато запитів. Спробуйте пізніше.")

    @Test
    fun aLimitedLoginDisplaysTheGermanRateLimitMessage(): Promise<Unit> =
        limitedLogin("de", "Zu viele Anfragen. Versuchen Sie es später erneut.")

    @Test
    fun aLimitedLoginDisplaysTheEnglishRateLimitMessage(): Promise<Unit> =
        limitedLogin("en", "Too many requests. Please try again later.")

    @Test
    fun aWrongPasswordStillDisplaysTheCredentialError(): Promise<Unit> {
        window.fetch = { _: dynamic, _: dynamic -> Promise.resolve<dynamic>(response(401, "")) }
        return start("en").then { submit() }.then {
            assertEquals("Check your credentials.", form.querySelector("[role=alert]").textContent as String)
            assertFalse(form.querySelector("[role=alert]").hidden as Boolean)
            assertEquals(initialUrl, window.location.href as String)
        }
    }

    @Test
    fun aNetworkFailureLeavesTheFormAvailableWithVisibleFeedback(): Promise<Unit> {
        window.fetch = { _: dynamic, _: dynamic -> Promise.reject(IllegalStateException("Network unavailable")) }
        return start("en").then { submit() }.then {
            assertFalse(form.querySelector("[role=alert]").hidden as Boolean)
            assertFalse(form.querySelector("button").disabled as Boolean)
            assertEquals("learner@example.test", form.querySelector("[name=j_username]").value as String)
            assertEquals(initialUrl, window.location.href as String)
        }
    }

    private fun limitedLogin(language: String, message: String): Promise<Unit> {
        window.fetch = { url: dynamic, options: dynamic ->
            destination = url as String
            submitted = options
            Promise.resolve<dynamic>(response(429, "<html lang='$language'><main><p role='status'>$message</p></main></html>"))
        }
        return start(language).then { submit() }.then {
            assertTrue(destination!!.endsWith("/j_security_check"))
            assertEquals("POST", submitted.method as String)
            assertEquals("same-origin", submitted.credentials as String)
            assertEquals("learner@example.test", submitted.body.get("j_username") as String)
            assertEquals(language, submitted.body.get("language") as String)
            val alert = form.querySelector("[role=alert]")
            assertFalse(alert.hidden as Boolean)
            assertContains(alert.textContent as String, message)
            assertFalse((alert.textContent as String).contains("<html"))
            assertEquals(initialUrl, window.location.href as String)
            assertEquals("learner@example.test", form.querySelector("[name=j_username]").value as String)
        }
    }

    private fun start(language: String): Promise<Unit> = Promise { resolve, reject ->
        form.method = "post"
        form.action = "/j_security_check"
        form.setAttribute("data-login", "")
        form.setAttribute("data-language", language)
        form.innerHTML = """
            <input name="j_username" type="email" value="learner@example.test" required>
            <input name="j_password" type="password" value="A learning password for the browser!" required>
            <input name="language" type="hidden" value="$language">
            <button type="submit">Sign in</button>
            <p role="alert" data-error hidden>Check your credentials.</p>
        """.trimIndent()
        document.body.appendChild(form)
        script.type = "module"
        script.src = "auth.js?rate-limit-test=${nextModule++}"
        script.onload = { _: dynamic -> resolve(Unit) }
        script.onerror = { _: dynamic -> reject(IllegalStateException("Could not load the real auth.js")) }
        document.head.appendChild(script)
    }

    private fun submit(): Promise<Unit> = Promise { resolve, _ ->
        form.querySelector("button").click()
        // Let the real async submit handler settle, including its response.text() continuation.
        window.setTimeout({ resolve(Unit) }, 0)
    }

    private fun response(status: Int, body: String): dynamic {
        val result = js("({ok:false})")
        result.status = status
        result.headers = js("({get: name => name.toLowerCase() === 'retry-after' ? '120' : 'text/html'})")
        result.text = { Promise.resolve(body) }
        return result
    }

    companion object {
        private var nextModule = 0
    }
}
