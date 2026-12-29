package com.bancodemo.transferencias.servicio;

/** Por qué no se hace una transferencia. El nombre se envía al cliente como código de error. */
public enum MotivoRechazo {
    CUENTAS_IGUALES("La cuenta de origen y la de destino tienen que ser distintas"),
    ORIGEN_NO_ENCONTRADO("La cuenta de origen no existe"),
    ORIGEN_BLOQUEADO("La cuenta de origen está bloqueada"),
    /** No distingue si la cuenta no existe o está bloqueada: el estado de una cuenta ajena es privado. */
    DESTINO_NO_DISPONIBLE("La cuenta de destino no puede recibir transferencias"),
    SALDO_INSUFICIENTE("No hay saldo suficiente"),
    CLAVE_REUTILIZADA("La clave de idempotencia ya se usó con otros datos");

    private final String mensaje;

    MotivoRechazo(String mensaje) {
        this.mensaje = mensaje;
    }

    public String getMensaje() {
        return mensaje;
    }
}
