package org.radheshyam.text_extractor_service.infrastructure.security
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.annotation.web.invoke
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.core.GrantedAuthority
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter
import org.springframework.security.web.SecurityFilterChain

@Configuration
@EnableWebSecurity
class SecurityConfig {

    @Bean
    fun securityFilterChain(http: HttpSecurity): SecurityFilterChain {
        http {
            csrf { disable() }                      // stateless API with bearer tokens
            sessionManagement { sessionCreationPolicy = SessionCreationPolicy.STATELESS }
            authorizeHttpRequests {
                authorize("/swagger-ui/**", permitAll)
                authorize("/v3/api-docs/**", permitAll)
//                authorize(HttpMethod.POST, "/api/documents/**", hasRole("uploader"))
                authorize("/api/**", hasAnyRole("user", "uploader"))
                authorize(anyRequest, authenticated)
            }
            oauth2ResourceServer {
                jwt { jwtAuthenticationConverter = keycloakJwtConverter() }
            }
        }
        return http.build()
    }

    private fun keycloakJwtConverter() = JwtAuthenticationConverter().apply {
        setPrincipalClaimName("preferred_username")
        setJwtGrantedAuthoritiesConverter { jwt ->
            val realmAccess = jwt.getClaim<Map<String, Any>>("realm_access")
            val roles = realmAccess?.get("roles") as? Collection<*> ?: emptyList<Any>()
            val authorities: Collection<GrantedAuthority> =
                roles.map { SimpleGrantedAuthority("ROLE_$it") }
            authorities
        }
    }
}