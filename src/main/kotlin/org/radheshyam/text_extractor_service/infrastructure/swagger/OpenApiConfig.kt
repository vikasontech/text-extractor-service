package org.radheshyam.text_extractor_service.infrastructure.swagger

import io.swagger.v3.oas.annotations.OpenAPIDefinition
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType
import io.swagger.v3.oas.annotations.security.*
import org.springframework.context.annotation.Configuration

@Configuration
@OpenAPIDefinition(security = [SecurityRequirement(name = "keycloak")])
@SecurityScheme(
    name = "keycloak",
    type = SecuritySchemeType.OAUTH2,
    flows = OAuthFlows(
        authorizationCode = OAuthFlow(
            authorizationUrl = "http://localhost:8180/realms/text-extractor/protocol/openid-connect/auth",
            tokenUrl = "http://localhost:8180/realms/text-extractor/protocol/openid-connect/token"
        )
    )
)
class OpenApiConfig