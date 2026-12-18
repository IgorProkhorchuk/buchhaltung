package org.ichderbuchhalter.auth.security

import io.quarkus.security.AuthenticationFailedException
import io.quarkus.security.identity.AuthenticationRequestContext
import io.quarkus.security.identity.IdentityProvider
import io.quarkus.security.identity.SecurityIdentity
import io.quarkus.security.identity.request.TrustedAuthenticationRequest
import io.quarkus.security.runtime.QuarkusSecurityIdentity
import io.smallrye.mutiny.Uni
import jakarta.enterprise.context.ApplicationScoped
import org.ichderbuchhalter.auth.application.Accounts

@ApplicationScoped
class AccountSessionIdentityProvider(private val accounts: Accounts) : IdentityProvider<TrustedAuthenticationRequest> {
    override fun getRequestType(): Class<TrustedAuthenticationRequest> = TrustedAuthenticationRequest::class.java
    override fun priority(): Int = IdentityProvider.SYSTEM_FIRST + 2

    override fun authenticate(
        request: TrustedAuthenticationRequest, context: AuthenticationRequestContext,
    ): Uni<SecurityIdentity> = context.runBlocking {
        // Failure must not fall through to JDBC's email lookup, including for cookies issued before V3.
        val account = accounts.findSession(request.principal) ?: throw AuthenticationFailedException()
        QuarkusSecurityIdentity.builder().setPrincipal(AccountPrincipal(account.subject, account.email)).build()
    }
}
