package com.bancodemo.transferencias.seguridad;

import java.time.Duration;
import java.time.Instant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

import com.bancodemo.transferencias.dominio.Usuario;
import com.bancodemo.transferencias.dto.TokenRespuesta;

@Component
public class EmisorDeTokens {

    static final String EMISOR = "bank-transfer-api";
    static final String CAMPO_ROL = "rol";

    private final JwtEncoder codificador;
    private final Duration duracion;

    EmisorDeTokens(JwtEncoder codificador, @Value("${seguridad.jwt.duracion}") Duration duracion) {
        this.codificador = codificador;
        this.duracion = duracion;
    }

    public TokenRespuesta emitir(Usuario usuario) {
        Instant ahora = Instant.now();
        JwtClaimsSet datos = JwtClaimsSet.builder()
                .issuer(EMISOR)
                .subject(usuario.getNombre())
                .issuedAt(ahora)
                .expiresAt(ahora.plus(duracion))
                .claim(CAMPO_ROL, usuario.getRol().name())
                .build();
        JwsHeader cabecera = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = codificador.encode(JwtEncoderParameters.from(cabecera, datos)).getTokenValue();
        return new TokenRespuesta(token, "Bearer", duracion.toSeconds());
    }
}
