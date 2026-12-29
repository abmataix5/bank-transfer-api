package com.bancodemo.transferencias.servicio;

/** Al ser una RuntimeException, Spring deshace la transacción cuando sale del servicio. */
public class TransferenciaRechazadaException extends RuntimeException {

    private final MotivoRechazo motivo;

    public TransferenciaRechazadaException(MotivoRechazo motivo) {
        super(motivo.getMensaje());
        this.motivo = motivo;
    }

    public MotivoRechazo getMotivo() {
        return motivo;
    }
}
