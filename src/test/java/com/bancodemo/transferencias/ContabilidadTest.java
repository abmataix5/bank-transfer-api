package com.bancodemo.transferencias;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/** Reglas que deben cumplir los datos guardados, comprobadas con SQL y sin pasar por la aplicación. */
@TestDeIntegracion
class ContabilidadTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void elSaldoDeCadaCuentaCoincideConLaSumaDeSusApuntes() {
        assertThat(contar("SELECT COUNT(*) FROM cuentas")).isPositive();

        assertThat(contar("""
                SELECT COUNT(*)
                FROM cuentas c
                WHERE c.saldo <> (
                    SELECT COALESCE(SUM(CASE a.tipo WHEN 'HABER' THEN a.importe ELSE -a.importe END), 0)
                    FROM apuntes a
                    WHERE a.cuenta_id = c.id)
                """)).isZero();
    }

    @Test
    void elSaldoDeCadaCuentaCoincideConElDeSuUltimoApunte() {
        assertThat(contar("""
                SELECT COUNT(*)
                FROM cuentas c
                JOIN apuntes a ON a.cuenta_id = c.id
                WHERE a.id = (SELECT MAX(u.id) FROM apuntes u WHERE u.cuenta_id = c.id)
                  AND a.saldo_posterior <> c.saldo
                """)).isZero();
    }

    @Test
    void cadaTransferenciaTieneUnDebeEnOrigenYUnHaberEnDestinoPorElMismoImporte() {
        assertThat(contar("SELECT COUNT(*) FROM transferencias")).isPositive();

        assertThat(contar("""
                SELECT COUNT(*)
                FROM transferencias t
                LEFT JOIN apuntes d ON d.transferencia_id = t.id AND d.tipo = 'DEBE'
                    AND d.cuenta_id = t.cuenta_origen_id AND d.importe = t.importe
                LEFT JOIN apuntes h ON h.transferencia_id = t.id AND h.tipo = 'HABER'
                    AND h.cuenta_id = t.cuenta_destino_id AND h.importe = t.importe
                WHERE d.id IS NULL OR h.id IS NULL
                """)).isZero();
    }

    @Test
    void elDineroTotalDelSistemaEsCero() {
        // Lo que tienen los clientes es exactamente lo que ha salido de la cuenta interna.
        BigDecimal total = jdbc.queryForObject("SELECT SUM(saldo) FROM cuentas", BigDecimal.class);

        assertThat(total).isEqualByComparingTo(BigDecimal.ZERO);
    }

    private long contar(String sql) {
        return jdbc.queryForObject(sql, Long.class);
    }
}
