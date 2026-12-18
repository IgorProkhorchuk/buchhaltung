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
import org.ichderbuchhalter.auth.application.ResendConfirmationService
import org.ichderbuchhalter.auth.localization.AuthCopy

@Path("/auth/resend-verification")
@Produces(MediaType.TEXT_HTML)
class ResendConfirmationResource(
    private val service: ResendConfirmationService,
    private val pages: AuthenticationPages,
    private val context: RoutingContext,
) {
    @GET
    fun form(@QueryParam("language") @DefaultValue("uk") language: String): Response = pages.form("resend", language)

    @POST
    @Consumes(MediaType.APPLICATION_FORM_URLENCODED)
    fun resend(
        @FormParam("email") @DefaultValue("") email: String,
        @FormParam("language") @DefaultValue("uk") language: String,
    ): Response {
        val copy = AuthCopy.forLanguage(language)
        return pages.emailRequest(copy, service.resend(email, context.request().remoteAddress().host(), language), copy.accepted)
    }
}
