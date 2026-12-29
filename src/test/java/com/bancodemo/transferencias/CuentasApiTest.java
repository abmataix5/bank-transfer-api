package com.bancodemo.transferencias;

import static com.bancodemo.transferencias.CuentasDeEjemplo.ANA_AHORRO;
import static com.bancodemo.transferencias.CuentasDeEjemplo.ANA_CORRIENTE;
import static com.bancodemo.transferencias.CuentasDeEjemplo.BANCO;
import static com.bancodemo.transferencias.CuentasDeEjemplo.LUIS;
import static com.bancodemo.transferencias.CuentasDeEjemplo.MARTA_BLOQUEADA;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

@TestDeIntegracion
class CuentasApiTest {

    private static final String MOVIMIENTOS = "/cuentas/{numero}/movimientos";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void listaLasCuentasDeClientesSinLaCuentaInternaDelBanco() throws Exception {
        mockMvc.perform(get("/cuentas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].numero", contains(ANA_CORRIENTE, LUIS, ANA_AHORRO, MARTA_BLOQUEADA)));
    }

    @Test
    void muestraElSaldoComoTextoConDosDecimales() throws Exception {
        mockMvc.perform(get("/cuentas"))
                .andExpect(jsonPath("$[0].titular").value("Ana García"))
                .andExpect(jsonPath("$[0].estado").value("ACTIVA"))
                .andExpect(jsonPath("$[0].saldo").value("1889.85"))
                .andExpect(jsonPath("$[2].saldo").value("4400.00"))
                .andExpect(jsonPath("$[3].estado").value("BLOQUEADA"));
    }

    @Test
    void muestraLosMovimientosDelMasRecienteAlMasAntiguo() throws Exception {
        mockMvc.perform(get(MOVIMIENTOS, ANA_CORRIENTE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.elementos[*].concepto",
                        contains("Ahorro para el viaje", "Cena del viernes", "Alquiler", "Saldo inicial")))
                .andExpect(jsonPath("$.elementos[2].tipo").value("DEBE"))
                .andExpect(jsonPath("$.elementos[2].importe").value("250.25"))
                .andExpect(jsonPath("$.elementos[2].saldoPosterior").value("1249.75"))
                .andExpect(jsonPath("$.elementos[2].fecha").value("2026-01-05T10:30:00Z"))
                .andExpect(jsonPath("$.elementos[2].transferencia").isNotEmpty());
    }

    @Test
    void divideLosMovimientosEnPaginas() throws Exception {
        mockMvc.perform(get(MOVIMIENTOS, ANA_CORRIENTE).param("pagina", "1").param("tamano", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.elementos[*].concepto", contains("Saldo inicial")))
                .andExpect(jsonPath("$.pagina").value(1))
                .andExpect(jsonPath("$.tamano").value(3))
                .andExpect(jsonPath("$.totalElementos").value(4))
                .andExpect(jsonPath("$.totalPaginas").value(2));
    }

    @Test
    void limitaElTamanoDePagina() throws Exception {
        mockMvc.perform(get(MOVIMIENTOS, ANA_CORRIENTE).param("tamano", "100000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tamano").value(100));
    }

    @Test
    void elClienteNoPuedeCambiarElOrdenDeLosMovimientos() throws Exception {
        mockMvc.perform(get(MOVIMIENTOS, ANA_CORRIENTE).param("sort", "noExiste,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.elementos[0].concepto").value("Ahorro para el viaje"));
    }

    @Test
    void unaPaginaQueNoExisteDevuelveUnaListaVacia() throws Exception {
        mockMvc.perform(get(MOVIMIENTOS, ANA_CORRIENTE).param("pagina", "2147483647").param("tamano", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.elementos", hasSize(0)));
    }

    @Test
    void responde404SiLaCuentaNoExiste() throws Exception {
        mockMvc.perform(get(MOVIMIENTOS, "ES0000000000000000000000"))
                .andExpect(status().isNotFound());
    }

    @Test
    void responde404AlPedirLosMovimientosDeLaCuentaInterna() throws Exception {
        mockMvc.perform(get(MOVIMIENTOS, BANCO))
                .andExpect(status().isNotFound());
    }
}
