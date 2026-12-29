package com.bancodemo.transferencias.seguridad;

import java.io.IOException;
import java.util.UUID;

import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Da un identificador a cada petición. Aparece en la respuesta, en los registros y en la auditoría.
 * Lo genera siempre el servidor: si lo eligiera el cliente, podría falsear el rastro.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class IdentificadorDePeticion extends OncePerRequestFilter {

    public static final String CABECERA = "X-Request-Id";
    private static final String CLAVE_MDC = "peticion";

    /** Devuelve null fuera de una petición web. */
    public static String actual() {
        return MDC.get(CLAVE_MDC);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest peticion, HttpServletResponse respuesta, FilterChain cadena)
            throws ServletException, IOException {
        String identificador = UUID.randomUUID().toString();
        respuesta.setHeader(CABECERA, identificador);
        MDC.put(CLAVE_MDC, identificador);
        try {
            cadena.doFilter(peticion, respuesta);
        } finally {
            // El hilo atenderá después a otro cliente.
            MDC.remove(CLAVE_MDC);
        }
    }
}
