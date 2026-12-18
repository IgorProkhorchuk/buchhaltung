package org.ichderbuchhalter.auth.sessions

import io.restassured.response.Response
import org.ichderbuchhalter.auth.AuthenticationRequests

/** Follow Set-Cookie like a browser; snapshots represent independent copies retained by an attacker. */
internal class SessionBrowser(private val account: AuthenticationRequests) {
    private val cookies = mutableMapOf<String, String>()

    fun snapshot(): Map<String, String> = cookies.toMap()

    fun login(password: String = account.password): Response = remember(account.request().cookies(cookies)
        .formParam("j_username", account.email).formParam("j_password", password).post("/j_security_check"))

    fun identity(): Response = remember(account.request().cookies(cookies).get("/auth/me"))

    fun logout(origin: String = "http://localhost:8081"): Response =
        remember(account.request(origin).cookies(cookies).post("/auth/logout"))

    private fun remember(response: Response): Response {
        cookies.putAll(response.cookies)
        return response
    }
}
