package com.campushub.config;

import io.swagger.v3.oas.models.ExternalDocumentation;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.OpenAPI;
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
                .info(new Info()
                        .title("CampusHub API")
                        .description("CampusHub backend foundation API documentation")
                        .version("v1"))
                .externalDocs(new ExternalDocumentation()
                        .description("CampusHub Repository Documentation"));
    }
}