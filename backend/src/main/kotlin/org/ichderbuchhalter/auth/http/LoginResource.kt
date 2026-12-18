package org.ichderbuchhalter.auth.http

import io.quarkus.security.Authenticated
import io.quarkus.security.identity.SecurityIdentity
import io.vertx.ext.web.RoutingContext
import jakarta.ws.rs.DefaultValue
import jakarta.ws.rs.GET
import jakarta.ws.rs.POST
import jakarta.ws.rs.Path
import jakarta.ws.rs.Produces
import jakarta.ws.rs.QueryParam
import jakarta.ws.rs.core.MediaType
import jakarta.ws.rs.core.Response
import kotlinx.serialization.Serializable
import org.ichderbuchhalter.auth.application.SessionService
import org.ichderbuchhalter.auth.security.AccountPrincipal
import org.ichderbuchhalter.auth.security.SessionCookies

@Serializable
data class AccountIdentity(val email: String)

@Path("/auth")
class LoginResource(
    private val identity: SecurityIdentity,
    private val pages: AuthenticationPages,
    private val sessions: SessionService,
    private val cookies: SessionCookies,
    private val context: RoutingContext,
) {
    @GET
    @Path("/login")
    @Produces(MediaType.TEXT_HTML)
    fun login(@QueryParam("language") @DefaultValue("uk") language: String): Response = pages.form("login", language)

    @GET
    @Path("/account")
    @Authenticated
    @Produces(MediaType.TEXT_HTML)
    fun account(@QueryParam("language") @DefaultValue("uk") language: String): Response =
        pages.form("account", language, email = (identity.principal as AccountPrincipal).email)

    @GET
    @Path("/me")
    @Authenticated
    @Produces(MediaType.APPLICATION_JSON)
    fun me(): Response = Response.ok(AccountIdentity((identity.principal as AccountPrincipal).email))
        .header("Cache-Control", "no-store").build()

    @POST
    @Path("/logout")
    @Authenticated
    fun logout(): Response {
        sessions.revoke(cookies.read(context)!!)
        return signedOut()
    }

    @POST
    @Path("/logout-all")
    @Authenticated
    fun logoutAll(): Response {
        sessions.revokeAll(identity.principal.name)
        return signedOut()
    }

    private fun signedOut(): Response {
        cookies.clear(context)
        return Response.noContent().header("Cache-Control", "no-store").build()
    }
}
