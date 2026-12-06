package com.trabalho.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final AutenticacaoInterceptor autenticacaoInterceptor;
    private final AdminInterceptor adminInterceptor;

    // O Spring fornece os dois interceptores ao criar a configuração.
    public WebConfig(AutenticacaoInterceptor autenticacaoInterceptor,
                     AdminInterceptor adminInterceptor) {
        this.autenticacaoInterceptor = autenticacaoInterceptor;
        this.adminInterceptor = adminInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // Primeiro, valida o JWT e o guarda na requisição.
        registry.addInterceptor(autenticacaoInterceptor)
                .addPathPatterns("/perfil", "/usuarios/{id}")
                .order(0);

        // Depois, exige o perfil admin no caminho de exclusão.
        registry.addInterceptor(adminInterceptor)
                .addPathPatterns("/usuarios/{id}")
                .order(1);
    }
}