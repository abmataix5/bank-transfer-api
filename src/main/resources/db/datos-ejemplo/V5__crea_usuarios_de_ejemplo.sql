-- Usuarios ficticios. La contraseña de todos es "demo-1234" y está publicada en el README.
INSERT INTO usuarios (nombre, clave_hash, rol) VALUES ('ana', '$2y$12$.SFHFatu3HXgMIhMouD8I.y7PW79ZxWAYk0vT1iVv4gsH4q4uEzgW', 'CLIENTE');
INSERT INTO usuarios (nombre, clave_hash, rol) VALUES ('luis', '$2y$12$NrSKQl8mlWU9Qg0yc82gQumppyDmi/g.NrDGCdfoJfJD87/z5C8zy', 'CLIENTE');
INSERT INTO usuarios (nombre, clave_hash, rol) VALUES ('marta', '$2y$12$QrQ9iQ89lQLz3j02cIXcjOeUV0Cei/aazvKOg9wf2S/O1PGORZcMG', 'CLIENTE');
INSERT INTO usuarios (nombre, clave_hash, rol) VALUES ('auditoria', '$2y$12$ZZFpPreu9zwiHXDE15t0juVPcR4OPDizpTQOir3a/Wawtc0DPlxCi', 'AUDITOR');

UPDATE cuentas SET usuario_id = (SELECT id FROM usuarios WHERE nombre = 'ana')
WHERE numero IN ('ES1999990001470000001001', 'ES7399990001410000001002');
UPDATE cuentas SET usuario_id = (SELECT id FROM usuarios WHERE nombre = 'luis') WHERE numero = 'ES2799990001460000001003';
UPDATE cuentas SET usuario_id = (SELECT id FROM usuarios WHERE nombre = 'marta') WHERE numero = 'ES8199990001400000001004';
