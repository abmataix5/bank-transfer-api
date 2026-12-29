-- Personas y cuentas ficticias. Todo el dinero de los clientes sale de la cuenta interna del banco.
INSERT INTO cuentas (numero, titular, tipo, estado) VALUES ('ES8099990001450000000001', 'Banco Demo', 'INTERNA', 'ACTIVA');
INSERT INTO cuentas (numero, titular, tipo, estado) VALUES ('ES1999990001470000001001', 'Ana García', 'CLIENTE', 'ACTIVA');
INSERT INTO cuentas (numero, titular, tipo, estado) VALUES ('ES7399990001410000001002', 'Ana García', 'CLIENTE', 'ACTIVA');
INSERT INTO cuentas (numero, titular, tipo, estado) VALUES ('ES2799990001460000001003', 'Luis Pérez', 'CLIENTE', 'ACTIVA');
INSERT INTO cuentas (numero, titular, tipo, estado) VALUES ('ES8199990001400000001004', 'Marta Ruiz', 'CLIENTE', 'ACTIVA');

DECLARE
    banco          CONSTANT VARCHAR2(24) := 'ES8099990001450000000001';
    ana_corriente  CONSTANT VARCHAR2(24) := 'ES1999990001470000001001';
    ana_ahorro     CONSTANT VARCHAR2(24) := 'ES7399990001410000001002';
    luis           CONSTANT VARCHAR2(24) := 'ES2799990001460000001003';
    marta          CONSTANT VARCHAR2(24) := 'ES8199990001400000001004';

    PROCEDURE transferir(
        p_origen VARCHAR2, p_destino VARCHAR2, p_importe NUMBER, p_concepto VARCHAR2, p_fecha TIMESTAMP WITH TIME ZONE
    ) IS
        v_origen_id         cuentas.id%TYPE;
        v_destino_id        cuentas.id%TYPE;
        v_saldo_origen      cuentas.saldo%TYPE;
        v_saldo_destino     cuentas.saldo%TYPE;
        v_transferencia_id  transferencias.id%TYPE;
    BEGIN
        UPDATE cuentas SET saldo = saldo - p_importe WHERE numero = p_origen
        RETURNING id, saldo INTO v_origen_id, v_saldo_origen;

        UPDATE cuentas SET saldo = saldo + p_importe WHERE numero = p_destino
        RETURNING id, saldo INTO v_destino_id, v_saldo_destino;

        INSERT INTO transferencias (identificador, cuenta_origen_id, cuenta_destino_id, importe, concepto, fecha)
        VALUES (SYS_GUID(), v_origen_id, v_destino_id, p_importe, p_concepto, p_fecha)
        RETURNING id INTO v_transferencia_id;

        INSERT INTO apuntes (transferencia_id, cuenta_id, tipo, importe, saldo_posterior)
        VALUES (v_transferencia_id, v_origen_id, 'DEBE', p_importe, v_saldo_origen);

        INSERT INTO apuntes (transferencia_id, cuenta_id, tipo, importe, saldo_posterior)
        VALUES (v_transferencia_id, v_destino_id, 'HABER', p_importe, v_saldo_destino);
    END transferir;
BEGIN
    transferir(banco, ana_corriente, 1500.00, 'Saldo inicial', TIMESTAMP '2026-01-02 09:00:00 +00:00');
    transferir(banco, ana_ahorro, 5000.00, 'Saldo inicial', TIMESTAMP '2026-01-02 09:01:00 +00:00');
    transferir(banco, luis, 320.50, 'Saldo inicial', TIMESTAMP '2026-01-02 09:02:00 +00:00');
    transferir(banco, marta, 75.00, 'Saldo inicial', TIMESTAMP '2026-01-02 09:03:00 +00:00');
    transferir(ana_corriente, luis, 250.25, 'Alquiler', TIMESTAMP '2026-01-05 10:30:00 +00:00');
    transferir(luis, ana_corriente, 40.10, 'Cena del viernes', TIMESTAMP '2026-01-10 20:15:00 +00:00');
    transferir(ana_ahorro, ana_corriente, 600.00, 'Ahorro para el viaje', TIMESTAMP '2026-01-15 08:00:00 +00:00');

    UPDATE cuentas SET estado = 'BLOQUEADA' WHERE numero = marta;
END;
/
