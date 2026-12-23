package com.dentalclinic.shared.web;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty("springdoc.api-docs.enabled")
class OpenApiConfig {

    private static final String BEARER = "bearer";

    @Bean
    OpenAPI openApi() {
        return new OpenAPI()
                .info(new Info().title("Dental Clinic API").version("1").description("""
                        Appointment times are local time in the clinic, without an offset. \
                        Errors are RFC 9457 problem details; `code` is stable and `detail` is text for people."""))
                .components(new Components().addSecuritySchemes(BEARER, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")));
    }

    /** The paths that need a token are recognised the same way as in SecurityConfig. */
    @Bean
    OpenApiCustomizer requireTokenOutsidePublicPaths() {
        return api -> api.getPaths().forEach((path, item) -> item.readOperationsMap().forEach((method, operation) -> {
            boolean isPublic = path.startsWith("/api/auth/") || path.startsWith("/api/public/")
                    || path.startsWith("/api/reviews/") && method.name().equals("GET");
            if (!isPublic) {
                operation.setSecurity(List.of(new SecurityRequirement().addList(BEARER)));
            }
        }));
    }
}
