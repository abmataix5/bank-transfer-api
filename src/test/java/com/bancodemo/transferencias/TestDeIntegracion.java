package com.bancodemo.transferencias;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

/**
 * Arranca la aplicación completa contra un Oracle real.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
// Clave de firma solo para los tests, para que no dependan de .env.
@SpringBootTest(properties = "seguridad.jwt.clave=" + TestDeIntegracion.CLAVE_DE_FIRMA)
@ActiveProfiles("desarrollo")
@AutoConfigureMockMvc
@Import({OracleDePruebas.class, CuentasDePrueba.class, Sesiones.class})
public @interface TestDeIntegracion {

    String CLAVE_DE_FIRMA = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";
}
