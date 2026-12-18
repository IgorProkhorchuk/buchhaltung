package org.ichderbuchhalter.auth.limits

import io.quarkus.security.identity.AuthenticationRequestContext
import io.quarkus.arc.properties.IfBuildProperty
import io.quarkus.security.identity.IdentityProvider
import io.quarkus.security.identity.SecurityIdentity
import io.quarkus.security.identity.request.UsernamePasswordAuthenticationRequest
import io.smallrye.mutiny.Uni
import jakarta.inject.Singleton
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/** Observe the credential-provider boundary, then let the real JDBC provider verify the password. */
@IfBuildProperty(name = "app.auth.test-observe-password-requests", stringValue = "true")
@Singleton
class ObservedPasswordRequests : IdentityProvider<UsernamePasswordAuthenticationRequest> {
    private val requests = ConcurrentHashMap<String, AtomicInteger>()

    override fun getRequestType(): Class<UsernamePasswordAuthenticationRequest> =
        UsernamePasswordAuthenticationRequest::class.java

    override fun priority(): Int = IdentityProvider.SYSTEM_FIRST + 3

    override fun authenticate(
        request: UsernamePasswordAuthenticationRequest, context: AuthenticationRequestContext,
    ): Uni<SecurityIdentity> {
        requests.computeIfAbsent(normalize(request.username)) { AtomicInteger() }.incrementAndGet()
        return Uni.createFrom().nullItem()
    }

    fun count(email: String): Int = requests[normalize(email)]?.get() ?: 0

    private fun normalize(email: String): String = email.trim().lowercase(Locale.ROOT)
}
