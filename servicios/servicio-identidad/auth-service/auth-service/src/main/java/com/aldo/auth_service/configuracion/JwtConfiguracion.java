package com.aldo.auth_service.configuracion;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

@Configuration
public class JwtConfiguracion {

    @Value("${jwt.private-key-path}")
    private Resource rutaClavePrivada;

    @Value("${jwt.public-key-path}")
    private Resource rutaClavePublica;

    @Bean
    public RSAPrivateKey clavePrivada() throws Exception {

        String contenido = leerClave(rutaClavePrivada);

        String contenidoLimpio = contenido
                .replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "")
                .replaceAll("\\s", "");

        byte[] datos = Base64.getDecoder().decode(contenidoLimpio);

        PKCS8EncodedKeySpec especificacion =
                new PKCS8EncodedKeySpec(datos);

        KeyFactory fabrica = KeyFactory.getInstance("RSA");

        return (RSAPrivateKey) fabrica.generatePrivate(especificacion);
    }

    @Bean
    public RSAPublicKey clavePublica() throws Exception {

        String contenido = leerClave(rutaClavePublica);

        String contenidoLimpio = contenido
                .replace("-----BEGIN PUBLIC KEY-----", "")
                .replace("-----END PUBLIC KEY-----", "")
                .replaceAll("\\s", "");

        byte[] datos = Base64.getDecoder().decode(contenidoLimpio);

        X509EncodedKeySpec especificacion =
                new X509EncodedKeySpec(datos);

        KeyFactory fabrica = KeyFactory.getInstance("RSA");

        return (RSAPublicKey) fabrica.generatePublic(especificacion);
    }

    private String leerClave(Resource recurso) throws IOException {

        try (InputStream entrada = recurso.getInputStream()) {
            return new String(
                    entrada.readAllBytes(),
                    StandardCharsets.UTF_8
            );
        }
    }
}
