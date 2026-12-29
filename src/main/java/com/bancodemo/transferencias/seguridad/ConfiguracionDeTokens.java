package com.bancodemo.transferencias.seguridad;

import java.util.HexFormat;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

@Configuration(proxyBeanMethods = false)
class ConfiguracionDeTokens {

    private static final int BYTES_MINIMOS = 32;
    /** Cada punto duplica el trabajo de quien intente adivinar contraseñas a partir de los hashes. */
    private static final int COSTE_BCRYPT = 12;

    @Bean
    SecretKey claveDeFirma(@Value("${seguridad.jwt.clave}") String claveHexadecimal) {
        byte[] clave;
        try {
            clave = HexFormat.of().parseHex(claveHexadecimal);
        } catch (IllegalArgumentException ex) {
            // Sin la causa: su mensaje incluye parte de la clave.
            throw claveNoValida();
        }
        if (clave.length < BYTES_MINIMOS) {
            throw claveNoValida();
        }
        return new SecretKeySpec(clave, "HmacSHA256");
    }

    @Bean
    JwtEncoder codificadorDeTokens(SecretKey claveDeFirma) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(claveDeFirma));
    }

    /** Solo admite tokens firmados con HS256 y esta clave, emitidos por esta API y sin caducar. */
    @Bean
    JwtDecoder lectorDeTokens(SecretKey claveDeFirma) {
        NimbusJwtDecoder lector = NimbusJwtDecoder.withSecretKey(claveDeFirma).macAlgorithm(MacAlgorithm.HS256).build();
        lector.setJwtValidator(JwtValidators.createDefaultWithIssuer(EmisorDeTokens.EMISOR));
        return lector;
    }

    @Bean
    PasswordEncoder codificadorDeClaves() {
        return new BCryptPasswordEncoder(COSTE_BCRYPT);
    }

    private static IllegalStateException claveNoValida() {
        return new IllegalStateException("JWT_CLAVE no es válida. Genérala con: openssl rand -hex 32");
    }
}
