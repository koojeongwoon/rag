package org.tinyquest.rag.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.ExternalDocumentation;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    private static final String BASIC_AUTH_SCHEME = "basicAuth";

    @Bean
    public OpenAPI ragOpenApi(
            @Value("${spring.application.name:rag}") String appName,
            @Value("${springdoc.api-version:1.0.0}") String apiVersion,
            @Value("${springdoc.server-url:http://localhost:8080}") String serverUrl
    ) {
        Info info = new Info()
                .title(appName + " API")
                .version(apiVersion)
                .description("REST endpoints for document ingestion, retrieval, and QA workflows.")
                .contact(new Contact().name("RAG Team").email("support@example.com"))
                .license(new License().name("MIT License"));

        SecurityScheme basicAuth = new SecurityScheme()
                .type(SecurityScheme.Type.HTTP)
                .scheme("basic");

        return new OpenAPI()
                .info(info)
                .components(new Components().addSecuritySchemes(BASIC_AUTH_SCHEME, basicAuth))
                .addSecurityItem(new SecurityRequirement().addList(BASIC_AUTH_SCHEME))
                .servers(List.of(new Server().url(serverUrl)))
                .externalDocs(new ExternalDocumentation()
                        .description("Project repository and runbook")
                        .url("https://example.com/docs/rag"));
    }
}
