package com.bancodemo.transferencias;

import static com.bancodemo.transferencias.CuentasDeEjemplo.CONTRASENA;
import static com.bancodemo.transferencias.CuentasDeEjemplo.USUARIO_ANA;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.jayway.jsonpath.JsonPath;
import com.nimbusds.jose.jwk.source.ImmutableSecret;

@TestDeIntegracion
@ExtendWith(OutputCaptureExtension.class)
class InicioSesionTest {

    private static final String OTRA_CLAVE = "f".repeat(64);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CuentasDePrueba cuentas;

    @Autowired
    private Sesiones sesiones;

    @Autowired
    private PasswordEncoder codificador;

    @Test
    void elTokenDelInicioDeSesionDaAccesoALaApi() throws Exception {
        String respuesta = iniciar(USUARIO_ANA, CONTRASENA)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.segundosDeValidez").value(900))
                .andReturn().getResponse().getContentAsString();

        usar(JsonPath.read(respuesta, "$.token")).andExpect(status().isOk());
    }

    @Test
    void respondeLoMismoSiFallaLaContrasenaOSiElUsuarioNoExiste() throws Exception {
        String usuario = cuentas.crearCliente(codificador.encode("correcta"));

        String claveIncorrecta = iniciar(usuario, "incorrecta")
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andReturn().getResponse().getContentAsString();
        String sinUsuario = iniciar("no-existe", "incorrecta")
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();

        assertThat(claveIncorrecta).isEqualTo(sinUsuario);
    }

    @Test
    void bloqueaElAccesoTrasCincoContrasenasIncorrectas() throws Exception {
        String atacado = cuentas.crearCliente(codificador.encode("correcta"));
        String otro = cuentas.crearCliente(codificador.encode("correcta"));
        for (int i = 0; i < 5; i++) {
            iniciar(atacado, "intento-" + i).andExpect(status().isUnauthorized());
        }

        iniciar(atacado, "correcta").andExpect(status().isUnauthorized());
        iniciar(otro, "correcta").andExpect(status().isOk());

        assertThat(cuentas.auditoriaDe(atacado)).hasSize(6)
                .startsWith("INICIO_SESION RECHAZADO CLAVE_INCORRECTA")
                .endsWith("INICIO_SESION RECHAZADO ACCESO_BLOQUEADO");
    }

    @Test
    void indicaLosDatosQueFaltan() throws Exception {
        iniciar("", "").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.usuario").isNotEmpty())
                .andExpect(jsonPath("$.errores.clave").isNotEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/cuentas", "/cuentas/ES1999990001470000001001/movimientos",
            "/transferencias/00000000-0000-4000-8000-000000000000", "/auditoria", "/actuator/env", "/no-existe"})
    void sinTokenNoSeEntraEnNingunaRuta(String ruta) throws Exception {
        exigeToken(mockMvc.perform(get(ruta)));
    }

    @Test
    void sinTokenNoSePuedeTransferir() throws Exception {
        exigeToken(mockMvc.perform(post("/transferencias").contentType(MediaType.APPLICATION_JSON).content("{}")));
    }

    @Test
    void rechazaUnTokenCaducado() throws Exception {
        Instant haceUnaHora = Instant.now().minusSeconds(3600);

        exigeToken(usar(firmar(TestDeIntegracion.CLAVE_DE_FIRMA, "bank-transfer-api", haceUnaHora)));
    }

    @Test
    void rechazaUnTokenFirmadoConOtraClave() throws Exception {
        exigeToken(usar(firmar(OTRA_CLAVE, "bank-transfer-api", Instant.now())));
    }

    @Test
    void rechazaUnTokenDeOtroEmisor() throws Exception {
        exigeToken(usar(firmar(TestDeIntegracion.CLAVE_DE_FIRMA, "otra-api", Instant.now())));
    }

    /** Comprueba que los tres tests anteriores fallan por el motivo que dicen y no por cómo se construye el token. */
    @Test
    void aceptaUnTokenConstruidoIgualPeroCorrecto() throws Exception {
        usar(firmar(TestDeIntegracion.CLAVE_DE_FIRMA, "bank-transfer-api", Instant.now())).andExpect(status().isOk());
    }

    @Test
    void rechazaUnTokenConElUsuarioCambiado() throws Exception {
        String[] partes = sesiones.token(USUARIO_ANA).split("\\.");
        String datos = new String(Base64.getUrlDecoder().decode(partes[1]), StandardCharsets.UTF_8);
        String falsos = datos.replace("\"ana\"", "\"luis\"");
        assertThat(falsos).isNotEqualTo(datos);

        exigeToken(usar(partes[0] + "." + codificar(falsos) + "." + partes[2]));
    }

    @Test
    void rechazaUnTokenSinFirma() throws Exception {
        String datos = sesiones.token(USUARIO_ANA).split("\\.")[1];

        exigeToken(usar(codificar("{\"alg\":\"none\"}") + "." + datos + "."));
    }

    @Test
    void niContrasenasNiTokensAcabanEnLosRegistros(CapturedOutput salida) throws Exception {
        String usuario = cuentas.crearCliente(codificador.encode("secreto-correcto"));
        String respuesta = iniciar(usuario, "secreto-correcto").andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(respuesta, "$.token");
        iniciar(usuario, "secreto-equivocado");
        iniciar("secreto-en-la-casilla-del-usuario", "x");
        usar(token);
        usar(token + "roto");

        assertThat(salida.getAll()).doesNotContain("secreto-").doesNotContain(token);
    }

    private ResultActions iniciar(String usuario, String clave) throws Exception {
        return mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                {"usuario": "%s", "clave": "%s"}
                """.formatted(usuario, clave)));
    }

    private ResultActions usar(String token) throws Exception {
        return mockMvc.perform(get("/cuentas").with(Sesiones.conToken(token)));
    }

    private static void exigeToken(ResultActions respuesta) throws Exception {
        respuesta.andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer"))
                .andExpect(header().exists("X-Request-Id"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    private static String firmar(String clave, String emisor, Instant fecha) {
        SecretKeySpec claveDeFirma = new SecretKeySpec(HexFormat.of().parseHex(clave), "HmacSHA256");
        JwtClaimsSet datos = JwtClaimsSet.builder().issuer(emisor).subject(USUARIO_ANA).issuedAt(fecha)
                .expiresAt(fecha.plusSeconds(900)).claim("rol", "CLIENTE").build();
        return new NimbusJwtEncoder(new ImmutableSecret<>(claveDeFirma))
                .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), datos))
                .getTokenValue();
    }

    private static String codificar(String texto) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(texto.getBytes(StandardCharsets.UTF_8));
    }
}
