package org.ichderbuchhalter.auth.http

import io.vertx.ext.web.RoutingContext
import jakarta.ws.rs.Consumes
import jakarta.ws.rs.DefaultValue
import jakarta.ws.rs.FormParam
import jakarta.ws.rs.POST
import jakarta.ws.rs.Path
import jakarta.ws.rs.core.MediaType
import jakarta.ws.rs.core.Response
import org.ichderbuchhalter.auth.application.SignInService
import org.ichderbuchhalter.auth.application.SignInOutcome
import org.ichderbuchhalter.auth.localization.AuthCopy
import org.ichderbuchhalter.auth.security.SessionCookies

@Path("/j_security_check")
class LoginSubmissionResource(
    private val signIn: SignInService,
    private val cookies: SessionCookies,
    private val pages: AuthenticationPages,
    private val context: RoutingContext,
) {
    @POST
    @Consumes(MediaType.APPLICATION_FORM_URLENCODED)
    fun login(
        @FormParam("j_username") username: String?, @FormParam("j_password") password: String?,
        @FormParam("language") @DefaultValue("uk") language: String,
    ): Response {
        val copy = AuthCopy.forLanguage(language)
        return when (val outcome = signIn.signIn(
            username, password, context.request().remoteAddress().host(), cookies.read(context),
        )) {
            is SignInOutcome.SignedIn -> signedIn(outcome.token)
            SignInOutcome.Denied -> denied()
            is SignInOutcome.Limited -> pages.limited(copy, outcome.retryAfter, copy.loginTitle)
        }
    }

    private fun signedIn(token: String): Response {
        cookies.issue(context, token)
        return Response.ok().header("Cache-Control", "no-store").build()
    }

    private fun denied(): Response = Response.status(401).header("Cache-Control", "no-store").build()
}
