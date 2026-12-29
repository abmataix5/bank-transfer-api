package com.bancodemo.transferencias;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@TestDeIntegracion
class TransferenciasApiTest {

    private static final String NO_EXISTE = "ES0000000000000000000000";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CuentasDePrueba cuentas;

    @Autowired
    private Sesiones sesiones;

    @Test
    void mueveElDineroYDevuelveLaTransferencia() throws Exception {
        String origen = cuentas.crear("100.00");
        String destino = cuentas.crear("5.50");

        String url = transferir(origen, destino, "30.25", "Regalo")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.origen").value(origen))
                .andExpect(jsonPath("$.destino").value(destino))
                .andExpect(jsonPath("$.importe").value("30.25"))
                .andExpect(jsonPath("$.concepto").value("Regalo"))
                .andExpect(jsonPath("$.fecha").isNotEmpty())
                .andReturn().getResponse().getHeader("Location");

        assertThat(cuentas.saldo(origen)).isEqualByComparingTo("69.75");
        assertThat(cuentas.saldo(destino)).isEqualByComparingTo("35.75");

        consultar(url)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.origen").value(origen))
                .andExpect(jsonPath("$.importe").value("30.25"));
    }

    @Test
    void anotaElDebeYElHaberEnLosMovimientosDeCadaCuenta() throws Exception {
        String origen = cuentas.crear("100.00");
        String destino = cuentas.crear("0");

        transferir(origen, destino, "40", "Libros").andExpect(status().isCreated());

        consultar("/cuentas/{numero}/movimientos", origen)
                .andExpect(jsonPath("$.elementos[0].tipo").value("DEBE"))
                .andExpect(jsonPath("$.elementos[0].importe").value("40.00"))
                .andExpect(jsonPath("$.elementos[0].saldoPosterior").value("60.00"));
        consultar("/cuentas/{numero}/movimientos", destino)
                .andExpect(jsonPath("$.elementos[0].tipo").value("HABER"))
                .andExpect(jsonPath("$.elementos[0].importe").value("40.00"))
                .andExpect(jsonPath("$.elementos[0].saldoPosterior").value("40.00"));
    }

    @Test
    void permiteGastarTodoElSaldo() throws Exception {
        String origen = cuentas.crear("100.00");

        transferir(origen, cuentas.crear("0"), "100.00", "Todo").andExpect(status().isCreated());

        assertThat(cuentas.saldo(origen)).isEqualByComparingTo("0");
    }

    @Test
    void unConceptoEnBlancoSeGuardaComoVacio() throws Exception {
        transferir(cuentas.crear("10"), cuentas.crear("0"), "1", "  ")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.concepto").value(nullValue()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "0.00", "-1", "10.001", "10000000000000.00", "1e400", ""})
    void rechazaImportesNoValidos(String importe) throws Exception {
        String origen = cuentas.crear("100.00");

        esProblema(transferir(origen, cuentas.crear("0"), importe, "Prueba"), 400)
                .andExpect(jsonPath("$.errores.importe").isNotEmpty());

        noHaPasadoNada(origen, "100.00");
    }

    @Test
    void rechazaUnImporteQueNoEsUnNumero() throws Exception {
        esProblema(transferir(cuentas.crear("10"), cuentas.crear("0"), "diez", "Prueba"), 400);
    }

    @Test
    void indicaTodosLosCamposQueFaltan() throws Exception {
        esProblema(enviar("{}"), 400)
                .andExpect(jsonPath("$.errores.keys()", containsInAnyOrder("origen", "destino", "importe")));
    }

    @Test
    void rechazaUnConceptoDemasiadoLargo() throws Exception {
        esProblema(transferir(cuentas.crear("10"), cuentas.crear("0"), "1", "a".repeat(141)), 400)
                .andExpect(jsonPath("$.errores.concepto").isNotEmpty());
    }

    @Test
    void rechazaUnCuerpoQueNoEsJson() throws Exception {
        esProblema(enviar("esto no es JSON"), 400);
    }

    @Test
    void rechazaElMismoOrigenYDestino() throws Exception {
        String cuenta = cuentas.crear("100.00");

        esProblema(transferir(cuenta, cuenta, "10", "Prueba"), 400)
                .andExpect(jsonPath("$.codigo").value("CUENTAS_IGUALES"));

        noHaPasadoNada(cuenta, "100.00");
    }

    @Test
    void responde404SiLaCuentaDeOrigenNoExiste() throws Exception {
        esProblema(transferir(NO_EXISTE, cuentas.crear("0"), "10", "Prueba"), 404)
                .andExpect(jsonPath("$.codigo").value("ORIGEN_NO_ENCONTRADO"));
    }

    @Test
    void noPermiteSacarDineroDeLaCuentaInternaDelBanco() throws Exception {
        esProblema(transferir(CuentasDeEjemplo.BANCO, cuentas.crear("0"), "10", "Prueba"), 404)
                .andExpect(jsonPath("$.codigo").value("ORIGEN_NO_ENCONTRADO"));
    }

    @Test
    void rechazaUnaCuentaDeDestinoQueNoExiste() throws Exception {
        String origen = cuentas.crear("100.00");

        esProblema(transferir(origen, NO_EXISTE, "10", "Prueba"), 422)
                .andExpect(jsonPath("$.codigo").value("DESTINO_NO_DISPONIBLE"));

        noHaPasadoNada(origen, "100.00");
    }

    @Test
    void noRevelaQueLaCuentaDeDestinoEstaBloqueada() throws Exception {
        String origen = cuentas.crear("100.00");

        // Misma respuesta que si no existiera: el estado de la cuenta de otra persona es privado.
        esProblema(transferir(origen, cuentas.crearBloqueada("0"), "10", "Prueba"), 422)
                .andExpect(jsonPath("$.codigo").value("DESTINO_NO_DISPONIBLE"));

        noHaPasadoNada(origen, "100.00");
    }

    @Test
    void rechazaUnaCuentaDeOrigenBloqueada() throws Exception {
        String origen = cuentas.crearBloqueada("100.00");

        esProblema(transferir(origen, cuentas.crear("0"), "10", "Prueba"), 422)
                .andExpect(jsonPath("$.codigo").value("ORIGEN_BLOQUEADO"));

        noHaPasadoNada(origen, "100.00");
    }

    @Test
    void rechazaUnaTransferenciaSinSaldoSuficiente() throws Exception {
        String origen = cuentas.crear("100.00");

        esProblema(transferir(origen, cuentas.crear("0"), "100.01", "Prueba"), 422)
                .andExpect(jsonPath("$.codigo").value("SALDO_INSUFICIENTE"));

        noHaPasadoNada(origen, "100.00");
    }

    @Test
    void losErroresDeRutaYMetodoUsanElMismoFormato() throws Exception {
        esProblema(consultar("/transferencias"), 405);
        esProblema(consultar("/no-existe"), 404);
        esProblema(consultar("/transferencias/{id}", "no-es-un-uuid"), 400);
        esProblema(consultar("/transferencias/{id}", "00000000-0000-4000-8000-000000000000"), 404);
        esProblema(consultar("/cuentas/{numero}/movimientos", NO_EXISTE), 404);
    }

    private ResultActions consultar(String ruta, Object... datos) throws Exception {
        return mockMvc.perform(get(ruta, datos).with(sesiones.de(CuentasDePrueba.CLIENTE)));
    }

    private ResultActions transferir(String origen, String destino, String importe, String concepto) throws Exception {
        return enviar("""
                {"origen": "%s", "destino": "%s", "importe": "%s", "concepto": "%s"}
                """.formatted(origen, destino, importe, concepto));
    }

    private ResultActions enviar(String cuerpo) throws Exception {
        return mockMvc.perform(post("/transferencias")
                        .with(sesiones.de(CuentasDePrueba.CLIENTE))
                .header("Idempotency-Key", UUID.randomUUID())
                .contentType(MediaType.APPLICATION_JSON)
                .content(cuerpo));
    }

    private ResultActions esProblema(ResultActions respuesta, int estado) throws Exception {
        return respuesta
                .andExpect(status().is(estado))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(estado))
                .andExpect(jsonPath("$.detail").isNotEmpty());
    }

    private void noHaPasadoNada(String origen, String saldo) {
        assertThat(cuentas.saldo(origen)).isEqualByComparingTo(saldo);
        assertThat(cuentas.transferenciasDesde(origen)).isZero();
    }
}
