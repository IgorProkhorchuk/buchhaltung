package org.ichderbuchhalter.auth.application

import io.quarkus.security.AuthenticationFailedException
import io.quarkus.security.credential.PasswordCredential
import io.quarkus.security.identity.IdentityProviderManager
import io.quarkus.security.identity.request.UsernamePasswordAuthenticationRequest
import jakarta.enterprise.context.ApplicationScoped

@ApplicationScoped
class SignInService(private val identities: IdentityProviderManager, private val sessions: SessionService) {
    fun signIn(username: String?, password: String?, previousToken: String?): String? {
        if (username == null || password == null) return null
        val identity = try {
            identities.authenticateBlocking(UsernamePasswordAuthenticationRequest(username,
                PasswordCredential(password.toCharArray())))
        } catch (_: AuthenticationFailedException) {
            return null
        }
        // The subject comes from the same JDBC snapshot as the verified password hash.
        return sessions.create(identity.principal.name, previousToken)
    }
}
