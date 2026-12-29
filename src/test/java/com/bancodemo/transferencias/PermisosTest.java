package com.bancodemo.transferencias;

import static com.bancodemo.transferencias.CuentasDeEjemplo.USUARIO_AUDITORIA;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Intentos de un cliente de ver o mover el dinero de otro. */
@TestDeIntegracion
class PermisosTest {

    private static final String NO_EXISTE = "ES0000000000000000000000";
    private static final String MOVIMIENTOS = "/cuentas/{numero}/movimientos";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CuentasDePrueba cuentas;

    @Autowired
    private Sesiones sesiones;

    private String victima;
    private String cuentaVictima;
    private String atacante;
    private String cuentaAtacante;

    @BeforeEach
    void creaDosClientes() {
        victima = cuentas.crearCliente();
        cuentaVictima = cuentas.crearPara(victima, "100.00");
        atacante = cuentas.crearCliente();
        cuentaAtacante = cuentas.crearPara(atacante, "100.00");
    }

    @Test
    void noVeLosMovimientosDeOtroNiSabeSiLaCuentaExiste() throws Exception {
        consultar(victima, MOVIMIENTOS, cuentaVictima).andExpect(status().isOk());

        String ajena = cuerpo(consultar(atacante, MOVIMIENTOS, cuentaVictima).andExpect(status().isNotFound()));
        String inexistente = cuerpo(consultar(atacante, MOVIMIENTOS, NO_EXISTE).andExpect(status().isNotFound()));

        assertThat(ajena.replace(cuentaVictima, "")).isEqualTo(inexistente.replace(NO_EXISTE, ""));
    }

    @Test
    void noSacaDineroDeLaCuentaDeOtroNiSabeSiExiste() throws Exception {
        String ajena = cuerpo(transferir(atacante, UUID.randomUUID(), cuentaVictima, cuentaAtacante, "10.00")
                .andExpect(status().isNotFound()));
        String inexistente = cuerpo(transferir(atacante, UUID.randomUUID(), NO_EXISTE, cuentaAtacante, "10.00")
                .andExpect(status().isNotFound()));

        assertThat(ajena).isEqualTo(inexistente);
        assertThat(cuentas.saldo(cuentaVictima)).isEqualByComparingTo("100.00");
        assertThat(cuentas.saldo(cuentaAtacante)).isEqualByComparingTo("100.00");
    }

    @Test
    void noSeHacePasarPorOtroAnadiendoSuNombreALaPeticion() throws Exception {
        mockMvc.perform(post("/transferencias").with(sesiones.de(atacante))
                        .param("usuario", victima)
                        .header("Idempotency-Key", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"origen": "%s", "destino": "%s", "importe": "10.00", "usuario": "%s"}
                                """.formatted(cuentaVictima, cuentaAtacante, victima)))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/cuentas").with(sesiones.de(atacante)).param("usuario", victima))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].numero").value(cuentaAtacante));

        assertThat(cuentas.saldo(cuentaVictima)).isEqualByComparingTo("100.00");
    }

    @Test
    void noVeUnaTransferenciaEntreOtrasPersonas() throws Exception {
        String destinatario = cuentas.crearCliente();
        String url = transferir(victima, UUID.randomUUID(), cuentaVictima, cuentas.crearPara(destinatario, "0"), "10.00")
                .andExpect(status().isCreated()).andReturn().getResponse().getHeader("Location");

        consultar(victima, url).andExpect(status().isOk());
        consultar(destinatario, url).andExpect(status().isOk());
        consultar(atacante, url).andExpect(status().isNotFound());
    }

    @Test
    void repetirLaClaveDeOtroNoMuestraSuTransferencia() throws Exception {
        UUID clave = UUID.randomUUID();
        String deLaVictima = transferir(victima, clave, cuentaVictima, cuentaAtacante, "10.00")
                .andExpect(status().isCreated()).andReturn().getResponse().getHeader("Location");

        // Con los mismos datos se le trata como a cualquiera que use una cuenta ajena.
        transferir(atacante, clave, cuentaVictima, cuentaAtacante, "10.00").andExpect(status().isNotFound());
        // Con los suyos, hace su propia transferencia: la clave es de cada usuario.
        String delAtacante = transferir(atacante, clave, cuentaAtacante, cuentaVictima, "5.00")
                .andExpect(status().isCreated()).andReturn().getResponse().getHeader("Location");

        assertThat(delAtacante).isNotEqualTo(deLaVictima);
        assertThat(cuentas.saldo(cuentaVictima)).isEqualByComparingTo("95.00");
    }

    @Test
    void soloElAuditorVeLaAuditoria() throws Exception {
        consultar(USUARIO_AUDITORIA, "/auditoria").andExpect(status().isOk());
        prohibido(consultar(atacante, "/auditoria"));
    }

    @Test
    void elAuditorNoVeCuentasNiMueveDinero() throws Exception {
        prohibido(consultar(USUARIO_AUDITORIA, "/cuentas"));
        prohibido(consultar(USUARIO_AUDITORIA, MOVIMIENTOS, cuentaVictima));
        prohibido(consultar(USUARIO_AUDITORIA, "/transferencias/{id}", UUID.randomUUID()));
        prohibido(transferir(USUARIO_AUDITORIA, UUID.randomUUID(), cuentaVictima, cuentaAtacante, "10.00"));
    }

    private static void prohibido(ResultActions respuesta) throws Exception {
        respuesta.andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    private static String cuerpo(ResultActions respuesta) throws Exception {
        return respuesta.andReturn().getResponse().getContentAsString();
    }

    private ResultActions consultar(String usuario, String ruta, Object... datos) throws Exception {
        return mockMvc.perform(get(ruta, datos).with(sesiones.de(usuario)));
    }

    private ResultActions transferir(String usuario, UUID clave, String origen, String destino, String importe)
            throws Exception {
        return mockMvc.perform(post("/transferencias").with(sesiones.de(usuario))
                .header("Idempotency-Key", clave)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"origen": "%s", "destino": "%s", "importe": "%s", "concepto": "Prueba"}
                        """.formatted(origen, destino, importe)));
    }
}
