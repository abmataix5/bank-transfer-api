CREATE TABLE claves_idempotencia (
    id                NUMBER(19) GENERATED ALWAYS AS IDENTITY,
    clave             RAW(16) NOT NULL,
    -- SHA-256 de los datos de la petición. Permite detectar que la clave se reutiliza con otros distintos.
    huella            RAW(32) NOT NULL,
    transferencia_id  NUMBER(19),
    CONSTRAINT pk_claves_idempotencia PRIMARY KEY (id),
    CONSTRAINT uk_claves_idempotencia_clave UNIQUE (clave),
    CONSTRAINT uk_claves_idempotencia_transf UNIQUE (transferencia_id),
    CONSTRAINT fk_claves_idempotencia_transf FOREIGN KEY (transferencia_id) REFERENCES transferencias (id),
    -- La clave se inserta antes que la transferencia. Se comprueba al confirmar: nunca queda una clave sin transferencia.
    CONSTRAINT ck_claves_idempotencia_transf CHECK (transferencia_id IS NOT NULL) DEFERRABLE INITIALLY DEFERRED
);
