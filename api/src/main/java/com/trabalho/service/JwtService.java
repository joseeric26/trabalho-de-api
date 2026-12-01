package com.trabalho.service;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.trabalho.model.Usuario;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;

@Service
public class JwtService {

    private final JwtEncoder encoder;

    // O Spring lê JWT_SECRET quando cria este serviço.
    public JwtService(@Value("${JWT_SECRET}") String segredoBase64) {
        // Recupera os bytes da chave que você gerou no PowerShell.
        byte[] chave = Base64.getDecoder().decode(segredoBase64);
        this.encoder = new NimbusJwtEncoder(new ImmutableSecret<>(chave));
    }

    public String gerarToken(Usuario usuario) {
        Instant agora = Instant.now();

        // "sub" identifica o usuário. O perfil vem do cadastro no banco.
        JwtClaimsSet dados = JwtClaimsSet.builder()
                .subject(usuario.getId().toString())
                .claim("perfil", usuario.getPerfil())
                .issuedAt(agora)
                .expiresAt(agora.plus(1, ChronoUnit.HOURS))
                .build();

        // Assina com HS256 e devolve o token que será enviado no login.
        JwsHeader cabecalho = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(cabecalho, dados))
                .getTokenValue();
    }
}