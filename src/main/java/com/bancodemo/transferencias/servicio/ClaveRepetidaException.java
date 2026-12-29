package com.bancodemo.transferencias.servicio;

/** Otra petición con la misma clave ha terminado antes. No llega al cliente: el servicio la resuelve. */
class ClaveRepetidaException extends RuntimeException {

    ClaveRepetidaException(Throwable causa) {
        super("La clave de idempotencia ya está guardada", causa);
    }
}
