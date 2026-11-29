package com.norbert.tienda.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    public static final String BEARER_AUTH_SCHEME = "bearerAuth";

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Norbert Makeup - API REST Fullstack II")
                        .version("v1")
                        .description("API REST para la tienda Norbert Makeup con autenticacion JWT stateless "
                                + "y autorizacion basada en roles: ADMINISTRADOR (administracion total), "
                                + "VENDEDOR (gestion comercial de catalogo y ventas) y CLIENTE (compras y perfil propio)."))
                .servers(List.of(
                        new Server().url("https://tiendabackendp3.onrender.com").description("Produccion (Render)"),
                        new Server().url("http://localhost:8080").description("Desarrollo local")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_AUTH_SCHEME))
                .components(new Components()
                        .addSecuritySchemes(BEARER_AUTH_SCHEME, new SecurityScheme()
                                .name(BEARER_AUTH_SCHEME)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Ingrese el token JWT obtenido desde /api/v1/auth/login o /api/v1/auth/register")));
    }
}
