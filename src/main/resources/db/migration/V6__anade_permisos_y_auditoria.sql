ALTER TABLE cuentas ADD CONSTRAINT ck_cuentas_usuario CHECK (tipo = 'INTERNA' OR usuario_id IS NOT NULL);

-- Quién ordenó la transferencia. Queda vacío en los movimientos del propio banco.
ALTER TABLE transferencias ADD (
    usuario_id NUMBER(19),
    CONSTRAINT fk_transferencias_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id)
);
UPDATE transferencias t SET usuario_id = (SELECT c.usuario_id FROM cuentas c WHERE c.id = t.cuenta_origen_id);
CREATE INDEX ix_transferencias_usuario ON transferencias (usuario_id);

-- La clave pasa a ser única por usuario: así nadie choca con la de otro ni descubre que existe.
ALTER TABLE claves_idempotencia ADD (
    usuario_id NUMBER(19),
    CONSTRAINT fk_claves_idempotencia_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id)
);
UPDATE claves_idempotencia k SET usuario_id = (SELECT t.usuario_id FROM transferencias t WHERE t.id = k.transferencia_id);
ALTER TABLE claves_idempotencia MODIFY (usuario_id NOT NULL);
ALTER TABLE claves_idempotencia DROP CONSTRAINT uk_claves_idempotencia_clave;
ALTER TABLE claves_idempotencia ADD CONSTRAINT uk_claves_idempotencia_usuario UNIQUE (usuario_id, clave);

CREATE TABLE auditoria (
    id             NUMBER(19) GENERATED ALWAYS AS IDENTITY,
    fecha          TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    -- Vacío si el usuario no existe. No se guarda lo que escribió: a veces es una contraseña en la casilla equivocada.
    usuario_id     NUMBER(19),
    accion         VARCHAR2(20 CHAR) NOT NULL,
    resultado      VARCHAR2(10 CHAR) NOT NULL,
    motivo         VARCHAR2(40 CHAR),
    -- Identificador público de la transferencia creada
    transferencia  RAW(16),
    -- Permite encontrar en los registros de la aplicación todo lo que hizo la misma petición
    peticion       VARCHAR2(36 CHAR),
    CONSTRAINT pk_auditoria PRIMARY KEY (id),
    CONSTRAINT fk_auditoria_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id),
    CONSTRAINT ck_auditoria_accion CHECK (accion IN ('INICIO_SESION', 'TRANSFERENCIA')),
    CONSTRAINT ck_auditoria_resultado CHECK (resultado IN ('HECHO', 'RECHAZADO')),
    CONSTRAINT ck_auditoria_motivo CHECK (resultado = 'HECHO' OR motivo IS NOT NULL)
);

CREATE INDEX ix_auditoria_usuario ON auditoria (usuario_id, fecha);

CREATE TRIGGER tr_auditoria_inmutable
    BEFORE UPDATE OR DELETE ON auditoria
BEGIN
    RAISE_APPLICATION_ERROR(-20002, 'La auditoría no se modifica ni se borra');
END;
/
