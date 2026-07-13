package com.campushub.config;

import io.swagger.v3.oas.models.ExternalDocumentation;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configures the OpenAPI document and Swagger UI metadata.
 * This gives the backend a consistent API contract surface from day one.
 */
@Configuration
public class OpenApiConfig {

    /**
     * Builds the OpenAPI definition for CampusHub.
     *
     * @return configured OpenAPI bean
     */
    @Bean
    public OpenAPI campusHubOpenAPI() {
        return new OpenAPI()
                .components(new Components()
                        .addSecuritySchemes("bearerAuth", new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")))
                .info(new Info()
                        .title("CampusHub API")
                        .description("CampusHub V1 API documentation. Public catalog endpoints are open; write, moderation, and admin endpoints use JWT bearer authentication.")
                        .version("v1"))
                .externalDocs(new ExternalDocumentation()
                        .description("CampusHub Repository Documentation"));
    }
}
