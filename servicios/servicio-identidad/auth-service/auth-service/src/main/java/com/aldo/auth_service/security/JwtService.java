package com.aldo.auth_service.security;

import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;

import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.UnsupportedJwtException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class JwtService {

    private final RSAPrivateKey clavePrivada;
    private final RSAPublicKey clavePublica;

    @Value("${jwt.issuer}")
    private String emisor;

    @Value("${jwt.expiration-access-token}")
    private long expiracionAccessToken;

    @Value("${jwt.expiration-refresh-token}")
    private long expiracionRefreshToken;

    public String generateAccessToken(UsuarioPrincipal usuario) {
        return generateToken(usuario, "access", expiracionAccessToken);
    }

    public String generateRefreshToken(UsuarioPrincipal usuario) {
        return generateToken(usuario, "refresh", expiracionRefreshToken);
    }

    private String generateToken(UsuarioPrincipal usuario, String tipo, long duracion) {
        
        Instant ahora = Instant.now();

        List<String> roles = usuario.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .toList();

        return Jwts.builder()
                .issuer(emisor)
                .subject(usuario.getId().toString())
                .claim("roles", roles)
                .claim("type", tipo)
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plusMillis(duracion)))
                .signWith(clavePrivada, Jwts.SIG.RS256)
                .compact();
    }

    public UUID extraerIdUsuario(String token) {
        return UUID.fromString(extractClaims(token).getSubject());
    }

    public String extractTokenType(String token) {
        return extractClaims(token).get("type", String.class);
    }

    public boolean isValid(String token, UsuarioPrincipal usuario, String tipoEsperado) {
        try {
            return isValid(
                extractClaims(token),
                usuario,
                tipoEsperado
            );

        } catch (JwtException | IllegalArgumentException ex) {
            return false;
        }
    }

    public boolean isValid(Claims claims, UsuarioPrincipal usuario, String tipoEsperado) {
        return claims.getSubject().equals(usuario.getId().toString())
            && tipoEsperado.equals(claims.get("type", String.class));
    }

    public Claims extractClaims(String token) {
        
        Jws<Claims> jwt = Jwts.parser()
            .verifyWith(clavePublica)
            .requireIssuer(emisor)
            .build()
            .parseSignedClaims(token);

        if (!Jwts.SIG.RS256.getId().equals(jwt.getHeader().getAlgorithm())) {
            throw new UnsupportedJwtException(
                "El algoritmo del token no está permitido"
            );
        }

        return jwt.getPayload();
    }
}
