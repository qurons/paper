package com.foliomind.shared.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI contract (docs 08 §1, 11). Versioned under /api/v1; bearer JWT security scheme. The
 * generated document is asserted by OpenApiContractTest and exported in CI as a contract check.
 */
@Configuration
public class OpenApiConfig {

    private static final String BEARER = "bearerAuth";

    @Bean
    OpenAPI folioMindOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("FolioMind API")
                        .version("v1")
                        .description("Privacy-conscious, AI-powered document workspace API.")
                        .contact(new Contact().name("FolioMind")))
                .components(new Components().addSecuritySchemes(BEARER,
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER));
    }
}
