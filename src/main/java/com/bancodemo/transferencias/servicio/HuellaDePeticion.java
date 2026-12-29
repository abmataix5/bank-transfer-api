package com.bancodemo.transferencias.servicio;

import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

import com.bancodemo.transferencias.dto.SolicitudTransferencia;

/** Resume los datos de una petición. Dos peticiones con los mismos datos tienen la misma huella. */
final class HuellaDePeticion {

    private HuellaDePeticion() {
    }

    static byte[] de(SolicitudTransferencia solicitud) {
        StringBuilder datos = new StringBuilder();
        anadir(datos, solicitud.origen());
        anadir(datos, solicitud.destino());
        // "25.5" y "25.50" son el mismo importe.
        anadir(datos, solicitud.importe().setScale(2, RoundingMode.UNNECESSARY).toPlainString());
        anadir(datos, solicitud.concepto());
        return sha256(datos.toString());
    }

    // La longitud delante de cada dato evita que dos peticiones distintas den el mismo texto al unirlos.
    private static void anadir(StringBuilder datos, String dato) {
        if (dato == null) {
            datos.append("-;");
        } else {
            datos.append(dato.length()).append(':').append(dato).append(';');
        }
    }

    private static byte[] sha256(String texto) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(texto.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("Java garantiza que SHA-256 existe", ex);
        }
    }
}
