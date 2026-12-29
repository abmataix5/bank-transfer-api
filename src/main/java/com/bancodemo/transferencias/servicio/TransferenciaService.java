package com.bancodemo.transferencias.servicio;

import java.security.MessageDigest;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.bancodemo.transferencias.dominio.ClaveIdempotencia;
import com.bancodemo.transferencias.dto.SolicitudTransferencia;
import com.bancodemo.transferencias.dto.TransferenciaRespuesta;
import com.bancodemo.transferencias.repositorio.ClaveIdempotenciaRepository;
import com.bancodemo.transferencias.repositorio.TransferenciaRepository;

@Service
public class TransferenciaService {

    private final EjecutorDeTransferencias ejecutor;
    private final TransferenciaRepository transferencias;
    private final ClaveIdempotenciaRepository claves;

    public TransferenciaService(EjecutorDeTransferencias ejecutor, TransferenciaRepository transferencias,
            ClaveIdempotenciaRepository claves) {
        this.ejecutor = ejecutor;
        this.transferencias = transferencias;
        this.claves = claves;
    }

    /**
     * Hace la transferencia una sola vez por clave. Si la petición se repite, devuelve la transferencia original.
     * No abre una transacción propia: si la clave ya existe, la del ejecutor se deshace y hay que leer en otra.
     */
    public TransferenciaRespuesta transferir(UUID clave, SolicitudTransferencia solicitud) {
        if (solicitud.origen().equals(solicitud.destino())) {
            throw new TransferenciaRechazadaException(MotivoRechazo.CUENTAS_IGUALES);
        }
        byte[] huella = HuellaDePeticion.de(solicitud);
        Optional<TransferenciaRespuesta> anterior = buscarAnterior(clave, huella);
        if (anterior.isPresent()) {
            return anterior.get();
        }
        try {
            return ejecutor.ejecutar(clave, huella, solicitud);
        } catch (ClaveRepetidaException ex) {
            // Otra petición igual ha terminado entre la búsqueda y el guardado.
            return buscarAnterior(clave, huella).orElseThrow(() -> ex);
        }
    }

    public TransferenciaRespuesta consultar(UUID identificador) {
        return transferencias.findByIdentificador(identificador)
                .map(TransferenciaRespuesta::de)
                .orElseThrow(() -> new RecursoNoEncontradoException("La transferencia no existe"));
    }

    private Optional<TransferenciaRespuesta> buscarAnterior(UUID clave, byte[] huella) {
        Optional<ClaveIdempotencia> guardada = claves.findByClave(clave);
        if (guardada.isPresent() && !MessageDigest.isEqual(guardada.get().getHuella(), huella)) {
            throw new TransferenciaRechazadaException(MotivoRechazo.CLAVE_REUTILIZADA);
        }
        return guardada.map(ClaveIdempotencia::getTransferencia).map(TransferenciaRespuesta::de);
    }
}
