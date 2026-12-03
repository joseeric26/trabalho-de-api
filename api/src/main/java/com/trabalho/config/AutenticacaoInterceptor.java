package com.trabalho.config;

import com.trabalho.service.JwtService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AutenticacaoInterceptor implements HandlerInterceptor {

    private final JwtService jwtService;

    // O Spring fornece o serviço que verifica a assinatura e a expiração do token.
    public AutenticacaoInterceptor(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    // Executa antes do método do controller nas rotas protegidas.
    @Override
    public boolean preHandle(HttpServletRequest request,
                             HttpServletResponse response,
                             Object handler) {
        String cabecalho = request.getHeader(HttpHeaders.AUTHORIZATION);
        String prefixo = "Bearer ";

        // O cabeçalho deve começar com "Bearer " para identificar o tipo de token.
        if (cabecalho == null ||
                !cabecalho.regionMatches(true, 0, prefixo, 0, prefixo.length())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }

        // Extrai o token e rejeita um cabeçalho que contenha apenas o prefixo.
        String token = cabecalho.substring(prefixo.length()).trim();
        if (token.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }

        try {
            Jwt jwt = jwtService.validarToken(token);
            // Guarda o JWT validado para o controller ler o ID e o perfil.
            request.setAttribute("jwt", jwt);
            return true;
        } catch (JwtException erro) {
            // Um token inválido ou expirado gera HTTP 401.
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
    }
}