package com.bancodemo.transferencias;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doAnswer;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;

import com.bancodemo.transferencias.dominio.TipoApunte;
import com.bancodemo.transferencias.repositorio.ApunteRepository;

import jakarta.persistence.EntityManager;

@TestDeIntegracion
class FalloAMitadTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CuentasDePrueba cuentas;

    @Autowired
    private Sesiones sesiones;

    @Autowired
    private EntityManager entityManager;

    @MockitoSpyBean
    private ApunteRepository apuntes;

    @Test
    void siFallaEntreElDebeYElHaberNoQuedaNadaGuardado() throws Exception {
        String cliente = cuentas.crearCliente();
        String origen = cuentas.crearPara(cliente, "100.00");
        String destino = cuentas.crear("0");
        int apuntesAntes = cuentas.apuntes(origen);
        UUID clave = UUID.randomUUID();
        AtomicBoolean habiaCambiosEnOracle = new AtomicBoolean();

        doAnswer(llamada -> {
            // Envía a Oracle todo lo pendiente y comprueba que ya está escrito, aunque sin confirmar.
            // Sin esto, el test podría pasar solo porque aún no se había guardado nada.
            entityManager.flush();
            habiaCambiosEnOracle.set(cuentas.transferenciasDesde(origen) == 1
                    && cuentas.apuntes(origen) == apuntesAntes + 1
                    && cuentas.saldo(origen).intValueExact() == 70
                    && cuentas.existeLaClave(clave));
            throw new IllegalStateException("fallo provocado por el test");
        }).when(apuntes).save(argThat(apunte -> apunte != null && apunte.getTipo() == TipoApunte.HABER));

        mockMvc.perform(post("/transferencias")
                        .with(sesiones.de(cliente))
                        .header("Idempotency-Key", clave)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {"origen": "%s", "destino": "%s", "importe": "30.00", "concepto": "Prueba"}
                        """.formatted(origen, destino)))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(content().string(not(containsString("fallo provocado"))));

        assertThat(habiaCambiosEnOracle).as("la transferencia estaba a medias cuando falló").isTrue();
        assertThat(cuentas.saldo(origen)).isEqualByComparingTo("100.00");
        assertThat(cuentas.saldo(destino)).isEqualByComparingTo("0");
        assertThat(cuentas.transferenciasDesde(origen)).isZero();
        assertThat(cuentas.apuntes(origen)).isEqualTo(apuntesAntes);
        assertThat(cuentas.apuntes(destino)).isZero();
        assertThat(cuentas.existeLaClave(clave)).as("la clave queda libre para reintentar").isFalse();
        assertThat(cuentas.auditoriaDe(cliente)).as("no se anota lo que no ha ocurrido").isEmpty();
    }
}
