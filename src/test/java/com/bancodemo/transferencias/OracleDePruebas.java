package com.bancodemo.transferencias;

import java.time.Duration;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.oracle.OracleContainer;

/**
 * Oracle temporal para los tests. Usa la misma imagen que docker-compose.yml
 * para que un test no pase con una versión distinta de la que se ejecuta.
 */
@TestConfiguration(proxyBeanMethods = false)
class OracleDePruebas {

    // Es estático para que todos los tests usen el mismo Oracle, aunque Spring arranque la aplicación más de una vez.
    // La imagen "slim" prepara la base de datos al arrancar y puede superar el límite por defecto.
    private static final OracleContainer ORACLE = new OracleContainer("gvenzl/oracle-free:23.26.3-slim")
            .withStartupTimeout(Duration.ofMinutes(5));

    @Bean
    @ServiceConnection
    OracleContainer oracle() {
        return ORACLE;
    }
}
