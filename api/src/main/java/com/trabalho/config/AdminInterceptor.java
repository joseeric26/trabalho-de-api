package com.trabalho.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AdminInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request,
                             HttpServletResponse response,
                             Object handler) {

        // Lê o JWT que o AutenticacaoInterceptor já verificou.
        Jwt jwt = (Jwt) request.getAttribute("jwt");

        // Sem um JWT validado, a requisição precisa de autenticação.
        if (jwt == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }

        // Apenas o perfil admin pode prosseguir com a ação administrativa.
        if (!"admin".equals(jwt.getClaimAsString("perfil"))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        return true;
    }
}