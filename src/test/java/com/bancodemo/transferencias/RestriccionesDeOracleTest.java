package com.bancodemo.transferencias;

import static com.bancodemo.transferencias.CuentasDeEjemplo.ANA_CORRIENTE;
import static com.bancodemo.transferencias.CuentasDeEjemplo.BANCO;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

/** La base de datos protege las reglas aunque alguien se salte la aplicación. Cada test deshace sus cambios. */
@TestDeIntegracion
@Transactional
class RestriccionesDeOracleTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void unaCuentaDeClienteNoPuedeQuedarEnNegativo() {
        assertThatThrownBy(() -> jdbc.update("UPDATE cuentas SET saldo = -0.01 WHERE numero = ?", ANA_CORRIENTE))
                .hasMessageContaining("CK_CUENTAS_SALDO");
    }

    @Test
    void laCuentaInternaDelBancoSiPuedeEstarEnNegativo() {
        assertThat(jdbc.update("UPDATE cuentas SET saldo = -999999 WHERE numero = ?", BANCO)).isEqualTo(1);
    }

    @Test
    void elNumeroDeCuentaNoSeRepite() {
        assertThatThrownBy(() -> jdbc.update("""
                INSERT INTO cuentas (numero, titular, tipo, estado, saldo)
                VALUES (?, 'Otra persona', 'CLIENTE', 'ACTIVA', 0)
                """, ANA_CORRIENTE))
                .hasMessageContaining("UK_CUENTAS_NUMERO");
    }

    @Test
    void unaTransferenciaNoPuedeTenerElMismoOrigenYDestino() {
        assertThatThrownBy(() -> jdbc.update("""
                INSERT INTO transferencias (identificador, cuenta_origen_id, cuenta_destino_id, importe, concepto, fecha)
                SELECT SYS_GUID(), id, id, 10, 'Prueba', SYSTIMESTAMP FROM cuentas WHERE numero = ?
                """, ANA_CORRIENTE))
                .hasMessageContaining("CK_TRANSFERENCIAS_CUENTAS");
    }

    @Test
    void elImporteDeUnaTransferenciaTieneQueSerPositivo() {
        assertThatThrownBy(() -> jdbc.update("""
                INSERT INTO transferencias (identificador, cuenta_origen_id, cuenta_destino_id, importe, concepto, fecha)
                SELECT SYS_GUID(), o.id, d.id, 0, 'Prueba', SYSTIMESTAMP
                FROM cuentas o CROSS JOIN cuentas d WHERE o.numero = ? AND d.numero = ?
                """, BANCO, ANA_CORRIENTE))
                .hasMessageContaining("CK_TRANSFERENCIAS_IMPORTE");
    }

    @Test
    void unaTransferenciaNoPuedeTenerDosApuntesDelMismoTipo() {
        assertThatThrownBy(() -> jdbc.update("""
                INSERT INTO apuntes (transferencia_id, cuenta_id, tipo, importe, saldo_posterior)
                SELECT transferencia_id, cuenta_id, tipo, importe, saldo_posterior
                FROM apuntes FETCH FIRST 1 ROW ONLY
                """))
                .hasMessageContaining("UK_APUNTES_TRANSFERENCIA_TIPO");
    }

    @Test
    void unaClaveDeIdempotenciaNoSeGuardaSinSuTransferencia() {
        jdbc.update("INSERT INTO claves_idempotencia (clave, huella) VALUES (SYS_GUID(), HEXTORAW(?))", "00".repeat(32));

        // Hace ahora la comprobación que Oracle deja para el momento de confirmar.
        assertThatThrownBy(() -> jdbc.execute("SET CONSTRAINTS ALL IMMEDIATE"))
                .hasMessageContaining("CK_CLAVES_IDEMPOTENCIA_TRANSF");
    }

    @Test
    void losApuntesNoSeModifican() {
        assertThatThrownBy(() -> jdbc.update("UPDATE apuntes SET importe = importe + 1"))
                .hasMessageContaining("ORA-20001");
    }

    @Test
    void losApuntesNoSeBorran() {
        assertThatThrownBy(() -> jdbc.update("DELETE FROM apuntes"))
                .hasMessageContaining("ORA-20001");
    }
}
