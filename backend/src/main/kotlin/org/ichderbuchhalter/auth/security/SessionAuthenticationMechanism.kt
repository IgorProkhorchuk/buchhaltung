package org.ichderbuchhalter.auth.security

import io.quarkus.security.identity.IdentityProviderManager
import io.quarkus.security.identity.SecurityIdentity
import io.quarkus.security.identity.request.AuthenticationRequest
import io.quarkus.security.identity.request.TrustedAuthenticationRequest
import io.quarkus.vertx.http.runtime.security.ChallengeData
import io.quarkus.vertx.http.runtime.security.HttpAuthenticationMechanism
import io.quarkus.vertx.http.runtime.security.HttpSecurityUtils
import io.smallrye.mutiny.Uni
import io.vertx.ext.web.RoutingContext
import jakarta.enterprise.context.ApplicationScoped

@ApplicationScoped
class SessionAuthenticationMechanism(private val cookies: SessionCookies) : HttpAuthenticationMechanism {
    override fun authenticate(context: RoutingContext, manager: IdentityProviderManager): Uni<SecurityIdentity> {
        val token = cookies.read(context) ?: return Uni.createFrom().nullItem()
        return manager.authenticate(HttpSecurityUtils.setRoutingContextAttribute(
            TrustedAuthenticationRequest(token), context))
    }

    override fun getChallenge(context: RoutingContext): Uni<ChallengeData> =
        Uni.createFrom().item(ChallengeData(401, null, null))

    override fun getCredentialTypes(): Set<Class<out AuthenticationRequest>> =
        setOf(TrustedAuthenticationRequest::class.java)
}
