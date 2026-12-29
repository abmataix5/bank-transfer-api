package com.bancodemo.transferencias.dto;

import java.time.Instant;
import java.util.UUID;

import com.bancodemo.transferencias.dominio.Transferencia;

public record TransferenciaRespuesta(
        UUID id,
        String origen,
        String destino,
        String importe,
        String concepto,
        Instant fecha) {

    public static TransferenciaRespuesta de(Transferencia transferencia) {
        return new TransferenciaRespuesta(
                transferencia.getIdentificador(),
                transferencia.getOrigen().getNumero(),
                transferencia.getDestino().getNumero(),
                Importes.aTexto(transferencia.getImporte()),
                transferencia.getConcepto(),
                transferencia.getFecha());
    }
}
