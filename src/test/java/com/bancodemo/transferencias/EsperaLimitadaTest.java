package com.bancodemo.transferencias;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

/** Si otra operación retiene lo que hace falta, la API responde 503 en lugar de quedarse esperando. */
@TestDeIntegracion
class EsperaLimitadaTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CuentasDePrueba cuentas;

    @Autowired
    private Sesiones sesiones;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private TransactionTemplate transaccion;

    @Test
    void respondeQueEstaOcupadoSiLaCuentaSigueBloqueada() {
        String origen = cuentas.crear("100.00");
        String destino = cuentas.crear("0");
        UUID clave = UUID.randomUUID();

        MockHttpServletResponse respuesta = transaccion.execute(estado -> {
            jdbc.queryForList("SELECT id FROM cuentas WHERE numero = ? FOR UPDATE", origen);
            return transferirDesdeOtroHilo(clave, origen, destino);
        });

        estaOcupadoSinHaberMovidoNada(respuesta, origen);
        assertThat(transferirDesdeOtroHilo(clave, origen, destino).getStatus()).isEqualTo(201);
    }

    @Test
    void respondeQueEstaOcupadoSiOtraPeticionConLaMismaClaveNoTermina() {
        String origen = cuentas.crear("100.00");
        String destino = cuentas.crear("0");
        UUID clave = UUID.randomUUID();

        MockHttpServletResponse respuesta = transaccion.execute(estado -> {
            jdbc.update("""
                    INSERT INTO claves_idempotencia (usuario_id, clave, huella)
                    SELECT id, HEXTORAW(?), HEXTORAW(?) FROM usuarios WHERE nombre = ?
                    """, clave.toString().replace("-", ""), "00".repeat(32), CuentasDePrueba.CLIENTE);
            estado.setRollbackOnly();
            return transferirDesdeOtroHilo(clave, origen, destino);
        });

        estaOcupadoSinHaberMovidoNada(respuesta, origen);
        assertThat(transferirDesdeOtroHilo(clave, origen, destino).getStatus()).isEqualTo(201);
    }

    private void estaOcupadoSinHaberMovidoNada(MockHttpServletResponse respuesta, String origen) {
        assertThat(respuesta.getStatus()).isEqualTo(503);
        assertThat(respuesta.getHeader("Retry-After")).isEqualTo("1");
        assertThat(respuesta.getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        assertThat(cuentas.saldo(origen)).isEqualByComparingTo("100.00");
        assertThat(cuentas.transferenciasDesde(origen)).isZero();
    }

    // En el mismo hilo, la petición entraría en la transacción del test y no encontraría nada bloqueado.
    private MockHttpServletResponse transferirDesdeOtroHilo(UUID clave, String origen, String destino) {
        Callable<MockHttpServletResponse> peticion = () -> mockMvc.perform(post("/transferencias")
                        .with(sesiones.de(CuentasDePrueba.CLIENTE))
                        .header("Idempotency-Key", clave)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"origen": "%s", "destino": "%s", "importe": "10.00", "concepto": "Prueba"}
                                """.formatted(origen, destino)))
                .andReturn().getResponse();
        try {
            return EnParalelo.ejecutar(List.of(peticion)).getFirst();
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }
}
