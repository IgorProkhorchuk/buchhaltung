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
import org.ichderbuchhalter.auth.application.PasswordRecoveryService
import org.ichderbuchhalter.auth.application.PasswordResetOutcome
import org.ichderbuchhalter.auth.application.PasswordResetService
import org.ichderbuchhalter.auth.localization.AuthCopy

@Path("/auth")
@Produces(MediaType.TEXT_HTML)
class PasswordRecoveryResource(
    private val recovery: PasswordRecoveryService,
    private val reset: PasswordResetService,
    private val pages: AuthenticationPages,
    private val context: RoutingContext,
) {
    @GET
    @Path("/forgot-password")
    fun recoveryForm(@QueryParam("language") @DefaultValue("uk") language: String): Response = pages.form("forgot", language)

    @POST
    @Path("/forgot-password")
    @Consumes(MediaType.APPLICATION_FORM_URLENCODED)
    fun request(
        @FormParam("email") @DefaultValue("") email: String,
        @FormParam("language") @DefaultValue("uk") language: String,
    ): Response {
        val copy = AuthCopy.forLanguage(language)
        return pages.emailRequest(
            copy, recovery.request(email, context.request().remoteAddress().host(), language),
            copy.recoveryAccepted, copy.recoveryTitle,
        )
    }

    @GET
    @Path("/reset-password")
    fun resetForm(
        @QueryParam("token") @DefaultValue("") token: String,
        @QueryParam("language") @DefaultValue("uk") language: String,
    ): Response = pages.passwordReset(language, token)

    @POST
    @Path("/reset-password")
    @Consumes(MediaType.APPLICATION_FORM_URLENCODED)
    fun changePassword(
        @FormParam("token") @DefaultValue("") token: String,
        @FormParam("password") @DefaultValue("") password: String,
        @FormParam("language") @DefaultValue("uk") language: String,
    ): Response {
        val copy = AuthCopy.forLanguage(language)
        return when (reset.reset(token, password)) {
            PasswordResetOutcome.CHANGED -> pages.message(copy, copy.resetSucceeded, 200, copy.resetTitle)
            PasswordResetOutcome.INVALID_TOKEN -> pages.message(copy, copy.invalidToken, 400, copy.resetTitle)
            PasswordResetOutcome.INVALID_PASSWORD -> pages.passwordReset(language, token, copy.passwordHelp, 400)
        }
    }
}
