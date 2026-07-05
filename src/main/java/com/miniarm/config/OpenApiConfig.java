package com.miniarm.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * OpenAPI 3 / Swagger UI configuration.
 *
 * <ul>
 *     <li>Defines a global {@code bearerAuth} security scheme so the Swagger UI shows
 *         an "Authorize" button and sends {@code Authorization: Bearer ...} on requests.</li>
 *     <li>Groups endpoints into three logical tabs in Swagger UI:
 *         {@code auth}, {@code core}, and {@code audit}.</li>
 *     <li>Server URL is configurable via {@code miniarm.openapi.server-url} so the prod
 *         Swagger UI calls back to the deployed Railway host.</li>
 * </ul>
 */
@Configuration
public class OpenApiConfig {

    private static final String SECURITY_SCHEME_NAME = "bearerAuth";

    @Value("${releaseflow.openapi.server-url:http://localhost:8080}")
    private String serverUrl;

    @Bean
    public OpenAPI miniarmOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("ReleaseFlow API")
                        .version("1.0.0")
                        .description("""
                                ReleaseFlow - Enterprise Automated Release Management Platform.

                                Multi-tenant deployment orchestration with JWT-based auth, role-based access
                                (ADMIN / DEVELOPER / VIEWER), environment health, deployment lifecycle,
                                rollback, and an append-only audit trail.
                                """)
                        .contact(new Contact().name("ReleaseFlow").url("https://github.com/"))
                        .license(new License().name("MIT").url("https://opensource.org/licenses/MIT")))
                .servers(List.of(new Server().url(serverUrl).description("Active server")))
                .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME_NAME))
                .components(new Components().addSecuritySchemes(
                        SECURITY_SCHEME_NAME,
                        new SecurityScheme()
                                .name(SECURITY_SCHEME_NAME)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Paste your JWT access token (without the 'Bearer ' prefix).")));
    }

    @Bean
    public GroupedOpenApi authApi() {
        return GroupedOpenApi.builder()
                .group("auth")
                .displayName("Authentication")
                .pathsToMatch("/api/auth/**")
                .build();
    }

    @Bean
    public GroupedOpenApi coreApi() {
        return GroupedOpenApi.builder()
                .group("core")
                .displayName("Environments, Deployments & Users")
                .pathsToMatch(
                        "/api/environments/**",
                        "/api/deployments/**",
                        "/api/users/**")
                .build();
    }

    @Bean
    public GroupedOpenApi auditApi() {
        return GroupedOpenApi.builder()
                .group("audit")
                .displayName("Audit")
                .pathsToMatch("/api/audit/**")
                .build();
    }
}
