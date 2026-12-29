# bank-transfer-api

API que mueve dinero entre cuentas del mismo banco sin perderlo, duplicarlo ni dejar operaciones a medias.
Hecha con Java, Spring Boot y Oracle. Todos los datos son ficticios.

El proyecto está en construcción. Ya se pueden consultar cuentas y hacer transferencias. Lo siguiente es la concurrencia y la idempotencia, y después los usuarios y permisos.

## Qué necesitas

- Java 25 (por ejemplo, [Temurin](https://adoptium.net/temurin/releases/?version=25))
- Docker en marcha, con unos 4 GB de memoria disponibles
- Los puertos 1522 y 8080 libres

Maven no hace falta: `./mvnw` descarga la versión correcta la primera vez.

## Arrancar

1. Crea tu archivo de configuración y cambia las contraseñas:

   ```bash
   cp .env.example .env
   ```

2. Arranca Oracle. La orden termina cuando la base de datos está lista:

   ```bash
   docker compose up -d --wait
   ```

3. Arranca la API:

   ```bash
   ./mvnw spring-boot:run
   ```

4. En otra terminal, comprueba que funciona:

   ```bash
   curl http://localhost:8080/actuator/health
   ```

   Tiene que aparecer `"status":"UP"` en general y también dentro de `"db"`.

La API se para con `Ctrl+C` y Oracle con `docker compose stop`.

## Endpoints

| Método y ruta | Para qué |
|---|---|
| `GET /cuentas` | Ver las cuentas de clientes |
| `GET /cuentas/{numero}/movimientos?pagina=0&tamano=20` | Ver los movimientos de una cuenta, del más reciente al más antiguo. Máximo 100 por página |
| `POST /transferencias` | Hacer una transferencia |
| `GET /transferencias/{id}` | Ver una transferencia |

La base de datos arranca con cuentas y movimientos ficticios:

```bash
curl http://localhost:8080/cuentas/ES1999990001470000001001/movimientos
```

```json
{
  "elementos": [
    {
      "transferencia": "4a5c1f0e-6a0b-4c55-9d0e-0f6f3c1b2a77",
      "fecha": "2026-01-15T08:00:00Z",
      "tipo": "HABER",
      "concepto": "Ahorro para el viaje",
      "importe": "600.00",
      "saldoPosterior": "1889.85"
    }
  ],
  "pagina": 0,
  "tamano": 20,
  "totalElementos": 4,
  "totalPaginas": 1
}
```

El ejemplo muestra solo el primer movimiento. Los importes van como texto para que ningún cliente los convierta en números de coma flotante.

### Hacer una transferencia

```bash
curl -i http://localhost:8080/transferencias \
  -H 'Content-Type: application/json' \
  -d '{"origen": "ES1999990001470000001001", "destino": "ES2799990001460000001003", "importe": "25.50", "concepto": "Entradas"}'
```

| Caso | Código |
|---|---|
| Transferencia hecha | 201 |
| Datos no válidos, o la misma cuenta en origen y destino | 400 |
| La cuenta de origen no existe | 404 |
| La cuenta de destino no existe o está bloqueada | 422 |
| Cuenta de origen bloqueada o saldo insuficiente | 422 |

Todos los errores usan `application/problem+json` ([RFC 9457](https://www.rfc-editor.org/rfc/rfc9457)) y no muestran detalles internos:

```json
{
  "detail": "No hay saldo suficiente",
  "status": 422,
  "title": "Unprocessable Content",
  "codigo": "SALDO_INSUFICIENTE"
}
```

## Cómo se guarda el dinero

- Cada transferencia genera dos apuntes: un debe en la cuenta de origen y un haber en la de destino, por el mismo importe.
- La transferencia, sus dos apuntes y los dos saldos se guardan en una sola transacción. Un test provoca un fallo entre el debe y el haber y comprueba que no queda nada guardado.
- El saldo de una cuenta coincide siempre con la suma de sus haberes menos sus debes.
- Los saldos iniciales salen de una cuenta interna del banco, que puede ser negativa. Por eso la suma de todos los saldos es cero.
- Oracle protege estas reglas por su cuenta: impide saldos negativos en cuentas de clientes, y también modificar o borrar apuntes.

## Tests

```bash
./mvnw test
```

Usan su propio Oracle temporal, que se crea y se borra solo. Necesitan Docker, pero no `.env` ni el Oracle de desarrollo.

## Si algo falla

- **Has cambiado las contraseñas de `.env` y Oracle no te deja entrar.** Oracle solo las lee la primera vez que arranca. Para empezar de cero, **borrando todos los datos**: `docker compose down -v` y vuelve al paso 2.
- **`Falta en .env`.** No has hecho el paso 1.
