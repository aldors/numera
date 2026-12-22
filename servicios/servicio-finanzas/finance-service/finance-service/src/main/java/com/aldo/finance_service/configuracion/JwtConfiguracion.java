package com.aldo.finance_service.configuracion;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

@Configuration
public class JwtConfiguracion {

    @Value("${jwt.public-key-path}")
    private Resource rutaClavePublica;

    @Bean
    public RSAPublicKey clavePublica() throws Exception {

        String contenido = leerClave(rutaClavePublica);

        String contenidoLimpio = contenido
                .replace("-----BEGIN PUBLIC KEY-----", "")
                .replace("-----END PUBLIC KEY-----", "")
                .replaceAll("\\s", "");

        byte[] datos = Base64.getDecoder()
                .decode(contenidoLimpio);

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
