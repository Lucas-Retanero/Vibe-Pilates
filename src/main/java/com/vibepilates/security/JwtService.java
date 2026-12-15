package com.vibepilates.security;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;

@Service
public class JwtService {

    public static final String COOKIE = "vp_token";
    public static final Duration VALIDADE = Duration.ofHours(8);

    private final Key chave;

    public JwtService(@Value("${app.jwt.secret:}") String segredo) {
        if (segredo.isBlank()) {
            // Sem segredo configurado, cada reinício invalida as sessões.
            LoggerFactory.getLogger(JwtService.class).warn("JWT_SECRET não definido: usando chave temporária.");
            chave = Keys.secretKeyFor(SignatureAlgorithm.HS256);
        } else {
            chave = Keys.hmacShaKeyFor(segredo.getBytes(StandardCharsets.UTF_8));
        }
    }

    public String gerar(String idUsuario) {
        return Jwts.builder()
                .setSubject(idUsuario)
                .setExpiration(Date.from(Instant.now().plus(VALIDADE)))
                .signWith(chave)
                .compact();
    }

    public Optional<String> idDe(String token) {
        try {
            return Optional.ofNullable(Jwts.parserBuilder().setSigningKey(chave).build()
                    .parseClaimsJws(token).getBody().getSubject());
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
