package com.bancodemo.transferencias;

import static com.bancodemo.transferencias.CuentasDeEjemplo.USUARIO_AUDITORIA;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@TestDeIntegracion
class AuditoriaTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CuentasDePrueba cuentas;

    @Autowired
    private Sesiones sesiones;

    private String cliente;
    private String origen;
    private String destino;

    @BeforeEach
    void creaUnCliente() {
        cliente = cuentas.crearCliente();
        origen = cuentas.crearPara(cliente, "100.00");
        destino = cuentas.crear("0");
    }

    @Test
    void anotaLaTransferenciaHechaConSuIdentificadorYElDeLaPeticion() throws Exception {
        MockHttpServletResponse respuesta = transferir(UUID.randomUUID(), "10.00");
        assertThat(respuesta.getStatus()).isEqualTo(201);

        ultimoRegistro()
                .andExpect(jsonPath("$.elementos[0].usuario").value(cliente))
                .andExpect(jsonPath("$.elementos[0].accion").value("TRANSFERENCIA"))
                .andExpect(jsonPath("$.elementos[0].resultado").value("HECHO"))
                .andExpect(jsonPath("$.elementos[0].motivo").value(nullValue()))
                .andExpect(jsonPath("$.elementos[0].transferencia")
                        .value(respuesta.getHeader("Location").replace("/transferencias/", "")))
                .andExpect(jsonPath("$.elementos[0].peticion").value(respuesta.getHeader("X-Request-Id")));
    }

    @Test
    void elRechazoQuedaAnotadoAunqueLaTransferenciaSeDeshaga() throws Exception {
        MockHttpServletResponse respuesta = transferir(UUID.randomUUID(), "100.01");
        assertThat(respuesta.getStatus()).isEqualTo(422);

        ultimoRegistro()
                .andExpect(jsonPath("$.elementos[0].usuario").value(cliente))
                .andExpect(jsonPath("$.elementos[0].resultado").value("RECHAZADO"))
                .andExpect(jsonPath("$.elementos[0].motivo").value("SALDO_INSUFICIENTE"))
                .andExpect(jsonPath("$.elementos[0].transferencia").value(nullValue()))
                .andExpect(jsonPath("$.elementos[0].peticion").value(respuesta.getHeader("X-Request-Id")));
    }

    @Test
    void repetirUnaPeticionNoLaAnotaDosVeces() throws Exception {
        UUID clave = UUID.randomUUID();
        transferir(clave, "10.00");
        transferir(clave, "10.00");

        assertThat(cuentas.auditoriaDe(cliente)).containsExactly("TRANSFERENCIA HECHO -");
    }

    @Test
    void anotaElInicioDeSesionFallidoSinGuardarElNombreQueNoExiste() throws Exception {
        mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                {"usuario": "no-existe", "clave": "cualquiera"}
                """)).andExpect(status().isUnauthorized());

        ultimoRegistro()
                .andExpect(jsonPath("$.elementos[0].accion").value("INICIO_SESION"))
                .andExpect(jsonPath("$.elementos[0].motivo").value("USUARIO_DESCONOCIDO"))
                .andExpect(jsonPath("$.elementos[0].usuario").value(nullValue()));
    }

    @Test
    void elClienteNoEligeElIdentificadorDeLaPeticion() throws Exception {
        String identificador = mockMvc.perform(get("/cuentas").with(sesiones.de(cliente)).header("X-Request-Id", "falso"))
                .andReturn().getResponse().getHeader("X-Request-Id");

        assertThat(UUID.fromString(identificador)).isNotNull();
    }

    private ResultActions ultimoRegistro() throws Exception {
        return mockMvc.perform(get("/auditoria").param("tamano", "1").with(sesiones.de(USUARIO_AUDITORIA)))
                .andExpect(status().isOk());
    }

    private MockHttpServletResponse transferir(UUID clave, String importe) throws Exception {
        return mockMvc.perform(post("/transferencias").with(sesiones.de(cliente))
                        .header("Idempotency-Key", clave)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"origen": "%s", "destino": "%s", "importe": "%s", "concepto": "Prueba"}
                                """.formatted(origen, destino, importe)))
                .andReturn().getResponse();
    }
}
