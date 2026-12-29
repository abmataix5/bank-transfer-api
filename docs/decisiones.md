# Decisiones de diseño

Qué se eligió, por qué y qué se pierde a cambio.

## Bloqueo pesimista de las cuentas

**Decisión.** Antes de mirar el saldo se bloquean las dos cuentas con `SELECT ... FOR UPDATE`.

**Por qué.** Sin bloqueo, dos transferencias pueden leer el mismo saldo y gastarlo las dos. En la primera versión del test de concurrencia, una cuenta con 100 € aceptó 20 transferencias simultáneas de 10 €.

**Alternativa.** Con bloqueo optimista, cada cuenta lleva un número de versión y el guardado falla si otro la ha cambiado. Va bien cuando hay pocos choques. Cuando muchas transferencias usan la misma cuenta, casi todas fallan y hay que reintentarlas.

**A cambio.** Las transferencias de una misma cuenta van en fila, y cada una ocupa una conexión mientras espera. Por eso cada bloqueo espera 3 segundos como máximo.

## Siempre el mismo orden de bloqueo

**Decisión.** Se bloquea primero la cuenta con el número menor, sea origen o destino.

**Por qué.** Si una transferencia de A a B bloquea A mientras otra de B a A bloquea B, cada una espera a la otra. Con un orden fijo, la segunda espera desde el principio y ese ciclo no puede formarse.

## Idempotencia con una restricción única

**Decisión.** El cliente envía un UUID en `Idempotency-Key`. La clave se guarda en la misma transacción que la transferencia y es única por usuario.

**Por qué.** Comprobar en Java si la clave existe no basta: entre la comprobación y el guardado puede entrar otra petición igual. La restricción de Oracle funciona también con varias copias de la API.

**Detalles**

- Se guarda una huella SHA-256 de los datos. Si la clave llega con datos distintos, se responde 422.
- Las cuentas se bloquean antes de guardar la clave. Un `INSERT` que choca con una clave sin confirmar espera sin límite; un bloqueo de fila admite un límite.
- La clave se guarda antes de comprobar el saldo. Así, una petición repetida recibe la transferencia original aunque ya no quede dinero.
- Si la transferencia se rechaza, la clave se deshace con ella y se puede reintentar.

**A cambio.** Las claves no caducan y la tabla crece. Un sistema real las borraría pasado un plazo.

## Dos apuntes además del saldo

**Decisión.** Cada transferencia guarda un debe y un haber, y también se actualiza el saldo de cada cuenta.

**Por qué.** Los apuntes explican de dónde sale cada céntimo y no se pueden modificar ni borrar. El saldo guardado evita sumar todo el historial en cada consulta y da una fila que bloquear. Un test comprueba con SQL que los dos coinciden.

## Reglas también en Oracle

**Decisión.** La base de datos impide saldos negativos en cuentas de clientes, apuntes modificados y claves sin transferencia, aunque Java ya lo controle.

**Por qué.** Una regla que solo está en el código se pierde con un error o con un cambio hecho directamente por SQL.

## Lo ajeno responde 404

**Decisión.** Una cuenta o transferencia de otra persona responde igual que una que no existe.

**Por qué.** Un 403 confirmaría que existe. Por lo mismo, no se indica si la cuenta de destino está bloqueada o no existe.

## Tokens cortos y sin estado

**Decisión.** Un JWT firmado con HS256, válido 15 minutos.

**Por qué.** Cualquier copia de la API puede comprobarlo sin consultar una sesión compartida. HS256 basta porque la misma aplicación firma y comprueba.

**A cambio.** No se puede anular antes de que caduque. Si otros servicios tuvieran que comprobar los tokens, haría falta una firma asimétrica para no compartir la clave.

## Auditoría en dos transacciones distintas

**Decisión.** Una transferencia hecha se anota en su propia transacción. Un rechazo se anota en otra, después de deshacer la primera.

**Por qué.** Así no hay transferencias sin anotar, y los rechazos no desaparecen al deshacer la operación.

## Arquitectura por capas

**Decisión.** Controladores, servicios y repositorios, en una sola aplicación.

**Por qué.** Hay pocas operaciones y una sola base de datos. Una arquitectura hexagonal o microservicios añadirían piezas sin resolver un problema actual, y repartir una transferencia entre servicios impediría guardarla en una sola transacción.

**Cuándo cambiaría.** Con más funcionalidades, el primer paso sería agrupar el código por áreas (`cuentas`, `transferencias`, `auditoria`).

## Tests con Oracle real

**Decisión.** Los tests usan Oracle en Docker con Testcontainers, no una base de datos en memoria.

**Por qué.** Los bloqueos, las restricciones y los triggers son la parte más delicada del proyecto, y cada base de datos los trata de forma distinta.

**A cambio.** Tardan más en arrancar y necesitan Docker.

## Qué queda fuera

- Otras divisas, transferencias a otros bancos y comisiones.
- Interfaz web y alta de usuarios.
- Límite de peticiones por dirección IP y anulación de tokens.
- Caducidad de las claves de idempotencia.
- Paginación por cursor. La actual cuenta todos los movimientos de la cuenta en cada página, y sería lenta con millones.
- Una conexión propia para las migraciones: el corte a los 10 segundos sin respuesta de Oracle también les afecta.
