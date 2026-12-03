package com.trabalho.service;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.trabalho.model.Usuario;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import javax.crypto.spec.SecretKeySpec;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;

@Service
public class JwtService {

    private final JwtEncoder encoder;
    // Verifica os tokens recebidos nas requisições.
    private final JwtDecoder decoder;

    // O Spring lê JWT_SECRET quando cria este serviço.
    public JwtService(@Value("${JWT_SECRET}") String segredoBase64) {
        // Recupera os bytes da chave que você gerou no PowerShell.
        byte[] chave = Base64.getDecoder().decode(segredoBase64);
        this.encoder = new NimbusJwtEncoder(new ImmutableSecret<>(chave));
        // Usa a mesma chave do login e aceita assinaturas com o algoritmo HS256.
        var verificador = NimbusJwtDecoder
                .withSecretKey(new SecretKeySpec(chave, "HmacSHA256"))
                .macAlgorithm(MacAlgorithm.HS256)
                .build();

        // Verifica os horários do token sem tolerância adicional após a expiração.
        verificador.setJwtValidator(new JwtTimestampValidator(Duration.ZERO));
        this.decoder = verificador;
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
    public Jwt validarToken(String token) {
        // Verifica a assinatura e rejeita um token expirado ou malformado.
        Jwt jwt = decoder.decode(token);

        // A API exige que todo token tenha uma data de expiração.
        if (jwt.getExpiresAt() == null) {
            throw new BadJwtException("Token sem data de expiração.");
        }

        return jwt;
    }
}