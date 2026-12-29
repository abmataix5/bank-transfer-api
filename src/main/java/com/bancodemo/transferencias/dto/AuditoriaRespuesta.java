package com.bancodemo.transferencias.dto;

import java.time.Instant;
import java.util.UUID;

import com.bancodemo.transferencias.dominio.RegistroAuditoria;

public record AuditoriaRespuesta(
        Instant fecha,
        String usuario,
        String accion,
        String resultado,
        String motivo,
        UUID transferencia,
        String peticion) {

    public static AuditoriaRespuesta de(RegistroAuditoria registro) {
        return new AuditoriaRespuesta(
                registro.getFecha(),
                registro.getUsuario() == null ? null : registro.getUsuario().getNombre(),
                registro.getAccion().name(),
                registro.getResultado().name(),
                registro.getMotivo(),
                registro.getTransferencia(),
                registro.getPeticion());
    }
}
