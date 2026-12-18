package org.ichderbuchhalter.auth.security

import io.vertx.core.http.Cookie
import io.vertx.core.http.CookieSameSite
import io.vertx.ext.web.RoutingContext
import jakarta.enterprise.context.ApplicationScoped

@ApplicationScoped
class SessionCookies {
    fun read(context: RoutingContext): String? = context.request().getCookie(NAME)?.value

    fun issue(context: RoutingContext, token: String) {
        context.response().addCookie(cookie(context, token))
    }

    fun clear(context: RoutingContext) {
        context.response().addCookie(cookie(context, "").setMaxAge(0))
    }

    private fun cookie(context: RoutingContext, value: String): Cookie = Cookie.cookie(NAME, value)
        .setPath("/").setHttpOnly(true).setSameSite(CookieSameSite.LAX).setSecure(context.request().isSSL)

    companion object {
        private const val NAME = "quarkus-credential"
    }
}
