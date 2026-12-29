CREATE TABLE usuarios (
    id          NUMBER(19) GENERATED ALWAYS AS IDENTITY,
    nombre      VARCHAR2(50 CHAR)  NOT NULL,
    clave_hash  VARCHAR2(100 CHAR) NOT NULL,
    rol         VARCHAR2(10 CHAR)  NOT NULL,
    CONSTRAINT pk_usuarios PRIMARY KEY (id),
    CONSTRAINT uk_usuarios_nombre UNIQUE (nombre),
    CONSTRAINT ck_usuarios_rol CHECK (rol IN ('CLIENTE', 'AUDITOR'))
);

ALTER TABLE cuentas ADD (
    usuario_id NUMBER(19),
    CONSTRAINT fk_cuentas_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id)
);

CREATE INDEX ix_cuentas_usuario ON cuentas (usuario_id);
