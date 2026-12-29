package com.bancodemo.transferencias;

import static com.bancodemo.transferencias.CuentasDeEjemplo.ANA_AHORRO;
import static com.bancodemo.transferencias.CuentasDeEjemplo.ANA_CORRIENTE;
import static com.bancodemo.transferencias.CuentasDeEjemplo.BANCO;
import static com.bancodemo.transferencias.CuentasDeEjemplo.LUIS;
import static com.bancodemo.transferencias.CuentasDeEjemplo.MARTA_BLOQUEADA;
import static com.bancodemo.transferencias.CuentasDeEjemplo.USUARIO_ANA;
import static com.bancodemo.transferencias.CuentasDeEjemplo.USUARIO_LUIS;
import static com.bancodemo.transferencias.CuentasDeEjemplo.USUARIO_MARTA;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@TestDeIntegracion
class CuentasApiTest {

    private static final String MOVIMIENTOS = "/cuentas/{numero}/movimientos";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private Sesiones sesiones;

    @Test
    void cadaClienteVeSoloSusCuentas() throws Exception {
        consultar(USUARIO_ANA, "/cuentas")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].numero", contains(ANA_CORRIENTE, ANA_AHORRO)));
        consultar(USUARIO_LUIS, "/cuentas")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].numero", contains(LUIS)));
    }

    @Test
    void muestraElSaldoComoTextoConDosDecimales() throws Exception {
        consultar(USUARIO_ANA, "/cuentas")
                .andExpect(jsonPath("$[0].titular").value("Ana García"))
                .andExpect(jsonPath("$[0].estado").value("ACTIVA"))
                .andExpect(jsonPath("$[0].saldo").value("1889.85"))
                .andExpect(jsonPath("$[1].saldo").value("4400.00"));
        consultar(USUARIO_MARTA, "/cuentas")
                .andExpect(jsonPath("$[0].numero").value(MARTA_BLOQUEADA))
                .andExpect(jsonPath("$[0].estado").value("BLOQUEADA"));
    }

    @Test
    void muestraLosMovimientosDelMasRecienteAlMasAntiguo() throws Exception {
        mockMvc.perform(get(MOVIMIENTOS, ANA_CORRIENTE).with(sesiones.de(USUARIO_ANA)))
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
        mockMvc.perform(get(MOVIMIENTOS, ANA_CORRIENTE).param("pagina", "1").param("tamano", "3").with(sesiones.de(USUARIO_ANA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.elementos[*].concepto", contains("Saldo inicial")))
                .andExpect(jsonPath("$.pagina").value(1))
                .andExpect(jsonPath("$.tamano").value(3))
                .andExpect(jsonPath("$.totalElementos").value(4))
                .andExpect(jsonPath("$.totalPaginas").value(2));
    }

    @Test
    void limitaElTamanoDePagina() throws Exception {
        mockMvc.perform(get(MOVIMIENTOS, ANA_CORRIENTE).param("tamano", "100000").with(sesiones.de(USUARIO_ANA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tamano").value(100));
    }

    @Test
    void elClienteNoPuedeCambiarElOrdenDeLosMovimientos() throws Exception {
        mockMvc.perform(get(MOVIMIENTOS, ANA_CORRIENTE).param("sort", "noExiste,asc").with(sesiones.de(USUARIO_ANA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.elementos[0].concepto").value("Ahorro para el viaje"));
    }

    @Test
    void unaPaginaQueNoExisteDevuelveUnaListaVacia() throws Exception {
        mockMvc.perform(get(MOVIMIENTOS, ANA_CORRIENTE).param("pagina", "2147483647").param("tamano", "100").with(sesiones.de(USUARIO_ANA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.elementos", hasSize(0)));
    }

    @Test
    void responde404SiLaCuentaNoExiste() throws Exception {
        mockMvc.perform(get(MOVIMIENTOS, "ES0000000000000000000000").with(sesiones.de(USUARIO_ANA)))
                .andExpect(status().isNotFound());
    }

    @Test
    void responde404AlPedirLosMovimientosDeLaCuentaInterna() throws Exception {
        mockMvc.perform(get(MOVIMIENTOS, BANCO).with(sesiones.de(USUARIO_ANA)))
                .andExpect(status().isNotFound());
    }

    private ResultActions consultar(String usuario, String ruta) throws Exception {
        return mockMvc.perform(get(ruta).with(sesiones.de(usuario)));
    }
}
