package com.bancodemo.transferencias.api;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

@Configuration(proxyBeanMethods = false)
class ConfiguracionOpenApi {

    private static final String TOKEN = "token";

    @Bean
    OpenAPI documentacion() {
        return new OpenAPI()
                .info(new Info()
                        .title("API de transferencias bancarias")
                        .version("1")
                        .description("""
                                Mueve dinero entre cuentas del mismo banco. Todos los datos son ficticios.

                                Los importes van como texto, con dos decimales. Los errores usan application/problem+json."""))
                .components(new Components().addSecuritySchemes(TOKEN, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                        .description("El token que devuelve POST /auth/login")))
                .addSecurityItem(new SecurityRequirement().addList(TOKEN));
    }
}
