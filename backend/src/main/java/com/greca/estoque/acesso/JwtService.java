package com.greca.estoque.acesso;

import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.exceptions.TokenExpiredException;
import com.auth0.jwt.interfaces.DecodedJWT;
import com.greca.estoque.shared.NaoAutenticadoException;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Gera e confere os JWT de login (assinados com HMAC-SHA256).
 * O segredo vem da variável de ambiente JWT_SEGREDO (mínimo de 32 caracteres) e nunca fica no código.
 */
@Service
public class JwtService {

    private static final Logger log = LoggerFactory.getLogger(JwtService.class);

    /** Por quanto tempo um login vale. Depois disso, entra de novo. */
    static final int HORAS_VALIDADE = 12;
    static final String EMISSOR = "estoque-greca";

    private final Algorithm algoritmo;
    private final JWTVerifier verificador;

    public JwtService(@Value("${app.jwt.segredo:}") String segredo) {
        byte[] chave;
        if (segredo.isBlank()) {
            // Sem segredo configurado (desenvolvimento): sorteia um. Os logins deixam de valer quando o backend reinicia.
            chave = new byte[64];
            new SecureRandom().nextBytes(chave);
            log.warn("JWT_SEGREDO não definido: usando um segredo temporário. Defina a variável em produção.");
        } else {
            chave = segredo.getBytes(StandardCharsets.UTF_8);
            if (chave.length < 32) {
                throw new IllegalStateException("JWT_SEGREDO precisa ter pelo menos 32 caracteres");
            }
        }
        this.algoritmo = Algorithm.HMAC256(chave);
        this.verificador = JWT.require(algoritmo).withIssuer(EMISSOR).build();
    }

    /** Token com: id do usuário (sub), nome, login, perfil e a versão dos tokens dele (ver). */
    String gerar(Usuario usuario) {
        Instant agora = Instant.now();
        return JWT.create()
                .withIssuer(EMISSOR)
                .withSubject(String.valueOf(usuario.getId()))
                .withClaim("nome", usuario.getNome())
                .withClaim("login", usuario.getLogin())
                .withClaim("perfil", usuario.getPerfil().name())
                .withClaim("ver", usuario.getVersaoToken())
                .withJWTId(UUID.randomUUID().toString())
                .withIssuedAt(agora)
                .withExpiresAt(agora.plus(HORAS_VALIDADE, ChronoUnit.HOURS))
                .sign(algoritmo);
    }

    /** Confere assinatura, emissor e validade. */
    DecodedJWT validar(String token) {
        if (token == null || token.isBlank()) {
            throw new NaoAutenticadoException("Faça login para continuar");
        }
        try {
            return verificador.verify(token);
        } catch (TokenExpiredException e) {
            throw new NaoAutenticadoException("Sua sessão expirou. Entre de novo");
        } catch (JWTVerificationException e) {
            throw new NaoAutenticadoException("Login inválido. Entre de novo");
        }
    }
}
