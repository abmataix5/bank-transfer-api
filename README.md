# bank-transfer-api

API que mueve dinero entre cuentas del mismo banco sin perderlo, duplicarlo ni dejar operaciones a medias.
Hecha con Java, Spring Boot y Oracle. Todos los datos son ficticios.

El proyecto está en construcción. De momento está hecha la base: la API arranca, se conecta a Oracle y comprueba su estado.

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

## Tests

```bash
./mvnw test
```

Usan su propio Oracle temporal, que se crea y se borra solo. Necesitan Docker, pero no `.env` ni el Oracle de desarrollo.

## Si algo falla

- **Has cambiado las contraseñas de `.env` y Oracle no te deja entrar.** Oracle solo las lee la primera vez que arranca. Para empezar de cero, **borrando todos los datos**: `docker compose down -v` y vuelve al paso 2.
- **`Falta en .env`.** No has hecho el paso 1.
