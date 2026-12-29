package com.bancodemo.transferencias;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Collections;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@TestDeIntegracion
class IdempotenciaTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CuentasDePrueba cuentas;

    @Autowired
    private Sesiones sesiones;

    @Test
    void repetirLaPeticionDevuelveLaTransferenciaOriginalSinMoverMasDinero() throws Exception {
        String origen = cuentas.crear("100.00");
        String destino = cuentas.crear("0");
        String clave = UUID.randomUUID().toString();

        MockHttpServletResponse primera = transferir(clave, origen, destino, "30.50")
                .andExpect(status().isCreated()).andReturn().getResponse();
        // El mismo importe escrito de otra forma no es una petición distinta.
        MockHttpServletResponse segunda = transferir(clave, origen, destino, "30.5")
                .andExpect(status().isCreated()).andReturn().getResponse();

        assertThat(segunda.getContentAsString()).isEqualTo(primera.getContentAsString());
        assertThat(segunda.getHeader("Location")).isEqualTo(primera.getHeader("Location"));
        assertThat(cuentas.transferenciasDesde(origen)).isEqualTo(1);
        assertThat(cuentas.saldo(origen)).isEqualByComparingTo("69.50");
    }

    @Test
    void devuelveLaOriginalAunqueYaNoQuedeSaldo() throws Exception {
        String origen = cuentas.crear("100.00");
        String destino = cuentas.crear("0");
        String clave = UUID.randomUUID().toString();

        transferir(clave, origen, destino, "100.00").andExpect(status().isCreated());
        transferir(clave, origen, destino, "100.00").andExpect(status().isCreated());

        assertThat(cuentas.saldo(destino)).isEqualByComparingTo("100.00");
    }

    @Test
    void rechazaLaMismaClaveConOtrosDatos() throws Exception {
        String origen = cuentas.crear("100.00");
        String destino = cuentas.crear("0");
        String clave = UUID.randomUUID().toString();
        transferir(clave, origen, destino, "10.00").andExpect(status().isCreated());

        transferir(clave, origen, destino, "20.00")
                .andExpect(status().is(422))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.codigo").value("CLAVE_REUTILIZADA"));

        assertThat(cuentas.saldo(origen)).isEqualByComparingTo("90.00");
    }

    @Test
    void unRechazoDejaLaClaveLibreParaReintentar() throws Exception {
        String origen = cuentas.crear("5.00");
        String destino = cuentas.crear("0");
        String clave = UUID.randomUUID().toString();
        transferir(clave, origen, destino, "10.00").andExpect(status().is(422));

        transferir(UUID.randomUUID().toString(), cuentas.crear("50.00"), origen, "50.00")
                .andExpect(status().isCreated());

        transferir(clave, origen, destino, "10.00").andExpect(status().isCreated());
        assertThat(cuentas.saldo(origen)).isEqualByComparingTo("45.00");
    }

    @Test
    void laClaveEsObligatoria() throws Exception {
        mockMvc.perform(post("/transferencias")
                        .with(sesiones.de(CuentasDePrueba.CLIENTE)).contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(cuentas.crear("10"), cuentas.crear("0"), "1")))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Falta la cabecera Idempotency-Key"));
    }

    @Test
    void laClaveTieneQueSerUnUuid() throws Exception {
        transferir("no-es-un-uuid", cuentas.crear("10"), cuentas.crear("0"), "1")
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @RepeatedTest(5)
    void veintePeticionesIgualesALaVezCreanUnaSolaTransferencia() throws Exception {
        String origen = cuentas.crear("1000.00");
        String destino = cuentas.crear("0");
        String clave = UUID.randomUUID().toString();

        List<MockHttpServletResponse> respuestas = EnParalelo.ejecutar(Collections.nCopies(20,
                () -> transferir(clave, origen, destino, "10.00").andReturn().getResponse()));

        assertThat(respuestas).extracting(MockHttpServletResponse::getStatus).containsOnly(201);
        assertThat(respuestas).extracting(respuesta -> respuesta.getHeader("Location")).doesNotContainNull();
        assertThat(respuestas.stream().map(respuesta -> respuesta.getHeader("Location")).distinct()).hasSize(1);
        assertThat(cuentas.transferenciasDesde(origen)).isEqualTo(1);
        assertThat(cuentas.saldo(origen)).isEqualByComparingTo("990.00");
        assertThat(cuentas.saldo(destino)).isEqualByComparingTo("10.00");
    }

    private ResultActions transferir(String clave, String origen, String destino, String importe) throws Exception {
        return mockMvc.perform(post("/transferencias")
                        .with(sesiones.de(CuentasDePrueba.CLIENTE))
                .header("Idempotency-Key", clave)
                .contentType(MediaType.APPLICATION_JSON)
                .content(cuerpo(origen, destino, importe)));
    }

    private static String cuerpo(String origen, String destino, String importe) {
        return """
                {"origen": "%s", "destino": "%s", "importe": "%s", "concepto": "Prueba"}
                """.formatted(origen, destino, importe);
    }
}
