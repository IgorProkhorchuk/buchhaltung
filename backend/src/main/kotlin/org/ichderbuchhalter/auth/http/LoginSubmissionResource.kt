package org.ichderbuchhalter.auth.http

import io.vertx.ext.web.RoutingContext
import jakarta.ws.rs.Consumes
import jakarta.ws.rs.FormParam
import jakarta.ws.rs.POST
import jakarta.ws.rs.Path
import jakarta.ws.rs.core.MediaType
import jakarta.ws.rs.core.Response
import org.ichderbuchhalter.auth.application.SignInService
import org.ichderbuchhalter.auth.security.SessionCookies

@Path("/j_security_check")
class LoginSubmissionResource(
    private val signIn: SignInService,
    private val cookies: SessionCookies,
    private val context: RoutingContext,
) {
    @POST
    @Consumes(MediaType.APPLICATION_FORM_URLENCODED)
    fun login(@FormParam("j_username") username: String?, @FormParam("j_password") password: String?): Response {
        val token = signIn.signIn(username, password, cookies.read(context)) ?: return denied()
        cookies.issue(context, token)
        return Response.ok().header("Cache-Control", "no-store").build()
    }

    private fun denied(): Response = Response.status(401).header("Cache-Control", "no-store").build()
}
