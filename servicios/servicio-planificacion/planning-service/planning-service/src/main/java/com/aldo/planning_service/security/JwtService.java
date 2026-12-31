package com.aldo.planning_service.security;

import java.security.interfaces.RSAPublicKey;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.UnsupportedJwtException;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class JwtService {

    private final RSAPublicKey clavePublica;

    @Value("${jwt.issuer}")
    private String emisor;

    public Claims extractClaims(String token) {

        Jws<Claims> jwt = Jwts.parser()
                .verifyWith(clavePublica)
                .requireIssuer(emisor)
                .build()
                .parseSignedClaims(token);

        if (!Jwts.SIG.RS256.getId().equals(jwt.getHeader().getAlgorithm())) {
            throw new UnsupportedJwtException("El algoritmo del token no está permitido");
        }

        return jwt.getPayload();
    }

    public UUID extraerIdUsuario(Claims claims) {

        return UUID.fromString(claims.getSubject());
    }

    public boolean esAccessToken(Claims claims) {

        return "access".equals(claims.get("type", String.class));
    }

    public boolean esTokenValido(String token) {

        try {

            Claims claims = extractClaims(token);

            extraerIdUsuario(claims);

            return esAccessToken(claims);

        } catch (JwtException | IllegalArgumentException ex) {

            return false;
        }
    }
}
