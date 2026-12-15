package org.radheshyam.text_extractor_service.infrastructure.security

import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken
import org.springframework.stereotype.Component

data class CurrentUser(
    val id: String,
    val username: String,
    val email: String?,
    val roles: Set<String>
) {
    fun hasRole(role: String) = role in roles
}

@Component
class CurrentUserProvider {
    fun get(): CurrentUser {
        val auth = SecurityContextHolder.getContext().authentication as? JwtAuthenticationToken
            ?: throw IllegalStateException("No authenticated user")
        return CurrentUser(
            id = auth.token.subject?.replace("-", "")?:"",
            username = auth.name,
            email = auth.token.getClaimAsString("email"),
            roles = auth.authorities.map { it.authority?.removePrefix("ROLE_")?:"" }.toSet()
        )
    }
}