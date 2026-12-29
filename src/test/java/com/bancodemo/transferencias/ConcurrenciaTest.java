package com.bancodemo.transferencias;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;

import org.junit.jupiter.api.RepeatedTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@TestDeIntegracion
class ConcurrenciaTest {

    private static final int REPETICIONES = 5;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CuentasDePrueba cuentas;

    @Autowired
    private Sesiones sesiones;

    @RepeatedTest(REPETICIONES)
    void veinteTransferenciasALaVezNoGastanMasDeLoQueHay() throws Exception {
        String origen = cuentas.crear("100.00");
        String destino = cuentas.crear("0");
        BigDecimal totalAntes = cuentas.dineroTotal();

        List<Integer> estados = EnParalelo.ejecutar(Collections.nCopies(20, transferir(origen, destino)));

        assertThat(estados).filteredOn(estado -> estado == 201).hasSize(10);
        assertThat(estados).filteredOn(estado -> estado == 422).hasSize(10);
        assertThat(cuentas.saldo(origen)).isEqualByComparingTo("0");
        assertThat(cuentas.saldo(destino)).isEqualByComparingTo("100.00");
        assertThat(cuentas.transferenciasDesde(origen)).isEqualTo(10);
        cuadraLaContabilidad(totalAntes, origen, destino);
    }

    @RepeatedTest(REPETICIONES)
    void lasTransferenciasCruzadasTerminanSinBloquearseEntreSi() throws Exception {
        String una = cuentas.crear("1000.00");
        String otra = cuentas.crear("1000.00");
        BigDecimal totalAntes = cuentas.dineroTotal();

        List<Callable<Integer>> tareas = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            tareas.add(transferir(una, otra));
            tareas.add(transferir(otra, una));
        }
        List<Integer> estados = EnParalelo.ejecutar(tareas);

        assertThat(estados).hasSize(40).containsOnly(201);
        assertThat(cuentas.saldo(una)).isEqualByComparingTo("1000.00");
        assertThat(cuentas.saldo(otra)).isEqualByComparingTo("1000.00");
        cuadraLaContabilidad(totalAntes, una, otra);
    }

    private Callable<Integer> transferir(String origen, String destino) {
        return () -> mockMvc.perform(post("/transferencias")
                        .with(sesiones.de(CuentasDePrueba.CLIENTE))
                        .header("Idempotency-Key", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"origen": "%s", "destino": "%s", "importe": "10.00", "concepto": "Prueba"}
                                """.formatted(origen, destino)))
                .andReturn().getResponse().getStatus();
    }

    private void cuadraLaContabilidad(BigDecimal totalAntes, String... numeros) {
        assertThat(cuentas.dineroTotal()).isEqualByComparingTo(totalAntes);
        for (String numero : numeros) {
            assertThat(cuentas.saldo(numero)).isEqualByComparingTo(cuentas.saldoSegunApuntes(numero));
        }
    }
}
