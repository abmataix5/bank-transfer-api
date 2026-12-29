package com.bancodemo.transferencias.dto;

import java.time.Instant;
import java.util.UUID;

import com.bancodemo.transferencias.dominio.Apunte;
import com.bancodemo.transferencias.dominio.TipoApunte;
import com.bancodemo.transferencias.dominio.Transferencia;

public record MovimientoRespuesta(
        UUID transferencia,
        Instant fecha,
        TipoApunte tipo,
        String concepto,
        String importe,
        String saldoPosterior) {

    public static MovimientoRespuesta de(Apunte apunte) {
        Transferencia transferencia = apunte.getTransferencia();
        return new MovimientoRespuesta(
                transferencia.getIdentificador(),
                transferencia.getFecha(),
                apunte.getTipo(),
                transferencia.getConcepto(),
                Importes.aTexto(apunte.getImporte()),
                Importes.aTexto(apunte.getSaldoPosterior()));
    }
}
