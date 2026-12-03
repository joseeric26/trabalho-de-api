package com.trabalho.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

// O Spring lê esta classe ao configurar as rotas da API.
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final AutenticacaoInterceptor autenticacaoInterceptor;

    // O Spring fornece o interceptor que verifica o JWT.
    public WebConfig(AutenticacaoInterceptor autenticacaoInterceptor) {
        this.autenticacaoInterceptor = autenticacaoInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // Verifica o token antes de executar o controller de /perfil.
        registry.addInterceptor(autenticacaoInterceptor)
                .addPathPatterns("/perfil");
    }
}