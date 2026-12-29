package com.bancodemo.transferencias;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.boot.test.context.TestComponent;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

/**
 * Crea cuentas nuevas para cada test, así ninguno depende de lo que hayan hecho los demás.
 * El saldo inicial sale de la cuenta interna, con sus apuntes, para no descuadrar la contabilidad.
 */
@TestComponent
class CuentasDePrueba {

    /** Titular de las cuentas cuando al test no le importa de quién son. */
    static final String CLIENTE = "cliente-de-prueba";

    private static final AtomicLong SIGUIENTE = new AtomicLong(1);

    private final JdbcTemplate jdbc;

    CuentasDePrueba(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Crea un cliente nuevo y devuelve su nombre. */
    String crearCliente() {
        return crearCliente("sin-contrasena");
    }

    String crearCliente(String claveHash) {
        String nombre = "cliente-" + SIGUIENTE.getAndIncrement();
        guardarCliente(nombre, claveHash);
        return nombre;
    }

    @Transactional
    String crear(String saldoInicial) {
        guardarCliente(CLIENTE, "sin-contrasena");
        return crearPara(CLIENTE, saldoInicial);
    }

    @Transactional
    String crearPara(String usuario, String saldoInicial) {
        String numero = "ES00%020d".formatted(SIGUIENTE.getAndIncrement());
        jdbc.update("""
                INSERT INTO cuentas (numero, titular, tipo, estado, usuario_id)
                SELECT ?, 'Cliente de prueba', 'CLIENTE', 'ACTIVA', id FROM usuarios WHERE nombre = ?
                """, numero, usuario);

        BigDecimal importe = new BigDecimal(saldoInicial);
        if (importe.signum() > 0) {
            ingresarDesdeElBanco(numero, importe);
        }
        return numero;
    }

    @Transactional
    String crearBloqueada(String saldoInicial) {
        String numero = crear(saldoInicial);
        jdbc.update("UPDATE cuentas SET estado = 'BLOQUEADA' WHERE numero = ?", numero);
        return numero;
    }

    BigDecimal saldo(String numero) {
        return jdbc.queryForObject("SELECT saldo FROM cuentas WHERE numero = ?", BigDecimal.class, numero);
    }

    int transferenciasDesde(String numero) {
        return jdbc.queryForObject("""
                SELECT COUNT(*) FROM transferencias t JOIN cuentas c ON c.id = t.cuenta_origen_id WHERE c.numero = ?
                """, Integer.class, numero);
    }

    int apuntes(String numero) {
        return jdbc.queryForObject("""
                SELECT COUNT(*) FROM apuntes a JOIN cuentas c ON c.id = a.cuenta_id WHERE c.numero = ?
                """, Integer.class, numero);
    }

    BigDecimal saldoSegunApuntes(String numero) {
        return jdbc.queryForObject("""
                SELECT COALESCE(SUM(CASE a.tipo WHEN 'HABER' THEN a.importe ELSE -a.importe END), 0)
                FROM apuntes a JOIN cuentas c ON c.id = a.cuenta_id WHERE c.numero = ?
                """, BigDecimal.class, numero);
    }

    boolean existeLaClave(UUID clave) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM claves_idempotencia WHERE clave = HEXTORAW(?)",
                Integer.class, clave.toString().replace("-", "")) == 1;
    }

    BigDecimal dineroTotal() {
        return jdbc.queryForObject("SELECT SUM(saldo) FROM cuentas", BigDecimal.class);
    }

    List<String> auditoriaDe(String usuario) {
        return jdbc.queryForList("""
                SELECT a.accion || ' ' || a.resultado || ' ' || COALESCE(a.motivo, '-')
                FROM auditoria a JOIN usuarios u ON u.id = a.usuario_id WHERE u.nombre = ? ORDER BY a.id
                """, String.class, usuario);
    }

    private void guardarCliente(String nombre, String claveHash) {
        jdbc.update("""
                INSERT INTO usuarios (nombre, clave_hash, rol)
                SELECT ?, ?, 'CLIENTE' FROM dual WHERE NOT EXISTS (SELECT 1 FROM usuarios WHERE nombre = ?)
                """, nombre, claveHash, nombre);
    }

    private void ingresarDesdeElBanco(String numero, BigDecimal importe) {
        String identificador = UUID.randomUUID().toString().replace("-", "");
        jdbc.update("UPDATE cuentas SET saldo = saldo - ? WHERE numero = ?", importe, CuentasDeEjemplo.BANCO);
        jdbc.update("UPDATE cuentas SET saldo = saldo + ? WHERE numero = ?", importe, numero);
        jdbc.update("""
                INSERT INTO transferencias (identificador, cuenta_origen_id, cuenta_destino_id, importe, concepto, fecha)
                SELECT HEXTORAW(?), o.id, d.id, ?, 'Saldo inicial', SYSTIMESTAMP
                FROM cuentas o CROSS JOIN cuentas d WHERE o.numero = ? AND d.numero = ?
                """, identificador, importe, CuentasDeEjemplo.BANCO, numero);
        apuntar(identificador, CuentasDeEjemplo.BANCO, "DEBE", importe);
        apuntar(identificador, numero, "HABER", importe);
    }

    private void apuntar(String identificador, String numero, String tipo, BigDecimal importe) {
        jdbc.update("""
                INSERT INTO apuntes (transferencia_id, cuenta_id, tipo, importe, saldo_posterior)
                SELECT t.id, c.id, ?, ?, c.saldo
                FROM transferencias t CROSS JOIN cuentas c WHERE t.identificador = HEXTORAW(?) AND c.numero = ?
                """, tipo, importe, identificador, numero);
    }
}
