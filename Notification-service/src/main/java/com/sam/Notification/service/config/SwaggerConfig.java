package com.sam.Notification.service.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI customOpenAPI(){
        final String securitySchemeName = "bearerAuth";
        return new OpenAPI()
                .info(new Info()
                        .title("Swagger configuration for authentication service")
                        .contact(new Contact()
                                .email("samaresh01maiti@gmail.com")
                                .name("samaresh Maiti"))
                        .description("The basic description of swagger config")
                        .license(new License().identifier("@samaresh"))
                        .termsOfService("All terms are reserved to @samaresh")
                        .version("v1.0.0"))
                .addSecurityItem(new SecurityRequirement().addList(securitySchemeName))
                .components(new Components()
                        .addSecuritySchemes(securitySchemeName, new SecurityScheme()
                                .name(securitySchemeName)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")));
    }
    @Bean
    public GroupedOpenApi publicApi() {
        return GroupedOpenApi.builder()
                .group("public-v1")
                .pathsToMatch("/api/v1/notification/**")
                .packagesToScan("com.sam.Notification.service.controller","com.sam.Notification.service.domain")
                .pathsToExclude("/api/v1/internal/**")
                .build();
    }

    @Bean
    @Profile("!prod")
    public GroupedOpenApi adminApi() {
        return GroupedOpenApi.builder()
                .group("internal-admin")
                .pathsToMatch("/api/v1/internal/**", "/api/v1/notification/admin/**", "/actuator/**")
                .build();
    }
}
