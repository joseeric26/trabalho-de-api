package com.trabalho.config;

import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

@Configuration
@SecurityScheme(
        name = "bearerAuth",              // Nome usado para identificar a autenticação na documentação.
        type = SecuritySchemeType.HTTP,   // O token é enviado pelo cabeçalho HTTP Authorization.
        scheme = "bearer",                // O Swagger acrescenta o prefixo Bearer ao token.
        bearerFormat = "JWT"              // Indica que a API usa tokens JWT.
)
public class OpenApiConfig {
}