package org.ichderbuchhalter.auth.http

import io.vertx.ext.web.RoutingContext
import jakarta.ws.rs.Consumes
import jakarta.ws.rs.DefaultValue
import jakarta.ws.rs.FormParam
import jakarta.ws.rs.GET
import jakarta.ws.rs.POST
import jakarta.ws.rs.Path
import jakarta.ws.rs.Produces
import jakarta.ws.rs.QueryParam
import jakarta.ws.rs.core.MediaType
import jakarta.ws.rs.core.Response
import org.ichderbuchhalter.auth.application.RegistrationOutcome
import org.ichderbuchhalter.auth.application.RegistrationService
import org.ichderbuchhalter.auth.localization.AuthCopy

@Path("/auth")
@Produces(MediaType.TEXT_HTML)
class RegistrationResource(
    private val service: RegistrationService,
    private val pages: AuthenticationPages,
    private val context: RoutingContext,
) {
    @GET
    @Path("/register")
    fun registration(@QueryParam("language") @DefaultValue("uk") language: String): Response =
        pages.form("register", language)

    @POST
    @Path("/register")
    @Consumes(MediaType.APPLICATION_FORM_URLENCODED)
    fun register(
        @FormParam("email") @DefaultValue("") email: String,
        @FormParam("password") @DefaultValue("") password: String,
        @FormParam("language") @DefaultValue("uk") language: String,
    ): Response {
        val copy = AuthCopy.forLanguage(language)
        return when (val outcome = service.register(email, password, context.request().remoteAddress().host(), language)) {
            RegistrationOutcome.Accepted -> pages.message(copy, copy.accepted, 202)
            RegistrationOutcome.InvalidInput -> pages.message(copy, copy.invalid, 400)
            RegistrationOutcome.MailUnavailable -> pages.message(copy, copy.unavailable, 503)
            is RegistrationOutcome.Limited -> pages.limited(copy, outcome.retryAfter, copy.registerTitle)
        }
    }

    @GET
    @Path("/verify")
    fun confirmation(
        @QueryParam("token") @DefaultValue("") token: String,
        @QueryParam("language") @DefaultValue("uk") language: String,
    ): Response = pages.form("verify", language, token)

    @POST
    @Path("/verify")
    @Consumes(MediaType.APPLICATION_FORM_URLENCODED)
    fun confirm(
        @FormParam("token") @DefaultValue("") token: String,
        @FormParam("language") @DefaultValue("uk") language: String,
    ): Response {
        val copy = AuthCopy.forLanguage(language)
        return if (service.confirm(token)) pages.message(copy, copy.confirmed, 200)
        else pages.message(copy, copy.invalidToken, 400)
    }
}
