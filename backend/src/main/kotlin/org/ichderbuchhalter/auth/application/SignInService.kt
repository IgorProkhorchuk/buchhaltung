package org.ichderbuchhalter.auth.application

import io.quarkus.security.AuthenticationFailedException
import io.quarkus.security.credential.PasswordCredential
import io.quarkus.security.identity.IdentityProviderManager
import io.quarkus.security.identity.request.UsernamePasswordAuthenticationRequest
import jakarta.enterprise.context.ApplicationScoped
import java.time.Duration

sealed interface SignInOutcome {
    data class SignedIn(val token: String) : SignInOutcome
    data object Denied : SignInOutcome
    data class Limited(val retryAfter: Duration) : SignInOutcome
}

@ApplicationScoped
class SignInService(
    private val identities: IdentityProviderManager,
    private val sessions: SessionService,
    private val limiter: LoginLimiter,
) {
    fun signIn(username: String?, password: String?, sourceIp: String, previousToken: String?): SignInOutcome {
        val email = username?.let(EmailAddress::parse)
        limiter.reserve(email, sourceIp)?.let { return SignInOutcome.Limited(it) }
        if (email == null || password == null) return SignInOutcome.Denied
        val identity = try {
            identities.authenticateBlocking(UsernamePasswordAuthenticationRequest(email,
                PasswordCredential(password.toCharArray())))
        } catch (_: AuthenticationFailedException) {
            return SignInOutcome.Denied
        }
        // The subject comes from the same JDBC snapshot as the verified password hash.
        val token = sessions.create(identity.principal.name, previousToken) ?: return SignInOutcome.Denied
        return SignInOutcome.SignedIn(token)
    }
}
