package com.trabalho.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

// Indica que esta classe contém configurações da aplicação.
@Configuration
public class SenhaConfig {

    // Registra o BCrypt para que o Spring possa fornecê-lo ao cadastro e ao login.
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}