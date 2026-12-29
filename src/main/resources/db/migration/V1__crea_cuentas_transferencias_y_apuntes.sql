CREATE TABLE cuentas (
    id       NUMBER(19) GENERATED ALWAYS AS IDENTITY,
    numero   VARCHAR2(24 CHAR)  NOT NULL,
    titular  VARCHAR2(100 CHAR) NOT NULL,
    tipo     VARCHAR2(10 CHAR)  NOT NULL,
    estado   VARCHAR2(10 CHAR)  NOT NULL,
    saldo    NUMBER(15, 2) DEFAULT 0 NOT NULL,
    CONSTRAINT pk_cuentas PRIMARY KEY (id),
    CONSTRAINT uk_cuentas_numero UNIQUE (numero),
    CONSTRAINT ck_cuentas_tipo CHECK (tipo IN ('CLIENTE', 'INTERNA')),
    CONSTRAINT ck_cuentas_estado CHECK (estado IN ('ACTIVA', 'BLOQUEADA')),
    -- Última barrera contra los descubiertos. La cuenta interna sí puede ser negativa: de ella sale el dinero.
    CONSTRAINT ck_cuentas_saldo CHECK (tipo = 'INTERNA' OR saldo >= 0)
);

CREATE TABLE transferencias (
    id                 NUMBER(19) GENERATED ALWAYS AS IDENTITY,
    -- UUID que se muestra al cliente. El id interno no sale de la aplicación porque se puede adivinar.
    identificador      RAW(16)                     NOT NULL,
    cuenta_origen_id   NUMBER(19)                  NOT NULL,
    cuenta_destino_id  NUMBER(19)                  NOT NULL,
    importe            NUMBER(15, 2)               NOT NULL,
    concepto           VARCHAR2(140 CHAR),
    fecha              TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    CONSTRAINT pk_transferencias PRIMARY KEY (id),
    CONSTRAINT uk_transferencias_identificador UNIQUE (identificador),
    CONSTRAINT fk_transferencias_origen FOREIGN KEY (cuenta_origen_id) REFERENCES cuentas (id),
    CONSTRAINT fk_transferencias_destino FOREIGN KEY (cuenta_destino_id) REFERENCES cuentas (id),
    CONSTRAINT ck_transferencias_importe CHECK (importe > 0),
    CONSTRAINT ck_transferencias_cuentas CHECK (cuenta_origen_id <> cuenta_destino_id)
);

-- Oracle no crea índices para las claves ajenas.
CREATE INDEX ix_transferencias_origen ON transferencias (cuenta_origen_id);
CREATE INDEX ix_transferencias_destino ON transferencias (cuenta_destino_id);

CREATE TABLE apuntes (
    id                NUMBER(19) GENERATED ALWAYS AS IDENTITY,
    transferencia_id  NUMBER(19)       NOT NULL,
    cuenta_id         NUMBER(19)       NOT NULL,
    tipo              VARCHAR2(5 CHAR) NOT NULL,
    importe           NUMBER(15, 2)    NOT NULL,
    saldo_posterior   NUMBER(15, 2)    NOT NULL,
    CONSTRAINT pk_apuntes PRIMARY KEY (id),
    CONSTRAINT uk_apuntes_transferencia_tipo UNIQUE (transferencia_id, tipo),
    CONSTRAINT fk_apuntes_transferencia FOREIGN KEY (transferencia_id) REFERENCES transferencias (id),
    CONSTRAINT fk_apuntes_cuenta FOREIGN KEY (cuenta_id) REFERENCES cuentas (id),
    CONSTRAINT ck_apuntes_tipo CHECK (tipo IN ('DEBE', 'HABER')),
    CONSTRAINT ck_apuntes_importe CHECK (importe > 0)
);

-- Sirve para buscar los movimientos de una cuenta ya ordenados.
CREATE INDEX ix_apuntes_cuenta ON apuntes (cuenta_id, id);

-- Un error contable se corrige con un apunte contrario, nunca cambiando el original.
CREATE TRIGGER tr_apuntes_inmutables
    BEFORE UPDATE OR DELETE ON apuntes
BEGIN
    RAISE_APPLICATION_ERROR(-20001, 'Los apuntes no se modifican ni se borran');
END;
/
