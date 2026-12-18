package org.ichderbuchhalter.auth.security

import io.quarkus.security.identity.AuthenticationRequestContext
import io.quarkus.security.identity.SecurityIdentity
import io.quarkus.security.identity.SecurityIdentityAugmentor
import io.quarkus.security.runtime.QuarkusSecurityIdentity
import io.smallrye.mutiny.Uni
import jakarta.enterprise.context.ApplicationScoped

/** Use the subject read alongside the verified password hash, never a later database lookup. */
@ApplicationScoped
class AccountIdentityAugmentor : SecurityIdentityAugmentor {
    override fun augment(identity: SecurityIdentity, context: AuthenticationRequestContext): Uni<SecurityIdentity> {
        if (identity.isAnonymous || identity.principal is AccountPrincipal) return Uni.createFrom().item(identity)
        val subject = identity.getAttribute<List<String>>("session_subject").single()
        val email = identity.getAttribute<List<String>>("email").single()
        return Uni.createFrom().item(QuarkusSecurityIdentity.builder(identity)
            .setPrincipal(AccountPrincipal(subject, email)).build())
    }
}
