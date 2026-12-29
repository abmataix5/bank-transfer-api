package com.bancodemo.transferencias;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** La documentación se genera a partir del código. Estos tests comprueban que cuenta lo mismo que hace la API. */
@TestDeIntegracion
class DocumentacionTest {

    private static final String TRANSFERIR = "$.paths['/transferencias'].post";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void incluyeTodasLasRutas() throws Exception {
        documentacion().andExpect(jsonPath("$.paths.keys()", containsInAnyOrder("/auth/login", "/cuentas",
                "/cuentas/{numero}/movimientos", "/transferencias", "/transferencias/{id}", "/auditoria")));
    }

    @Test
    void pideTokenEnTodasLasRutasMenosEnElInicioDeSesion() throws Exception {
        documentacion()
                .andExpect(jsonPath("$.security[0].token").exists())
                .andExpect(jsonPath("$.paths['/auth/login'].post.security.length()").value(0));
    }

    @Test
    void explicaLaTransferenciaConSuClaveYSusRespuestas() throws Exception {
        documentacion()
                .andExpect(jsonPath(TRANSFERIR + ".parameters[*].name", containsInAnyOrder("Idempotency-Key")))
                .andExpect(jsonPath(TRANSFERIR + ".parameters[0].required").value(true))
                .andExpect(jsonPath(TRANSFERIR + ".responses.keys()",
                        containsInAnyOrder("201", "400", "401", "403", "404", "422", "503")))
                .andExpect(jsonPath("$.components.schemas.SolicitudTransferencia.properties.importe.type")
                        .value("string"));
    }

    @Test
    void usaLosNombresRealesDeLaPaginacion() throws Exception {
        documentacion().andExpect(jsonPath("$.paths['/cuentas/{numero}/movimientos'].get.parameters[*].name",
                containsInAnyOrder("numero", "pagina", "tamano")));
    }

    @Test
    void laPaginaDeDocumentacionSeAbreSinToken() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    }

    private ResultActions documentacion() throws Exception {
        return mockMvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.paths.keys()", hasItems("/cuentas")));
    }
}
