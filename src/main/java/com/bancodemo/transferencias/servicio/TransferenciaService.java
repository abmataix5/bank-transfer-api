package com.bancodemo.transferencias.servicio;

import java.security.MessageDigest;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.bancodemo.transferencias.dominio.ClaveIdempotencia;
import com.bancodemo.transferencias.dominio.Usuario;
import com.bancodemo.transferencias.dto.SolicitudTransferencia;
import com.bancodemo.transferencias.dto.TransferenciaRespuesta;
import com.bancodemo.transferencias.repositorio.ClaveIdempotenciaRepository;
import com.bancodemo.transferencias.repositorio.TransferenciaRepository;
import com.bancodemo.transferencias.repositorio.UsuarioRepository;

/** Ningún método abre una transacción propia: la del ejecutor puede deshacerse, y después hay que leer o anotar. */
@Service
public class TransferenciaService {

    private final EjecutorDeTransferencias ejecutor;
    private final TransferenciaRepository transferencias;
    private final ClaveIdempotenciaRepository claves;
    private final UsuarioRepository usuarios;
    private final AuditoriaService auditoria;

    public TransferenciaService(EjecutorDeTransferencias ejecutor, TransferenciaRepository transferencias,
            ClaveIdempotenciaRepository claves, UsuarioRepository usuarios, AuditoriaService auditoria) {
        this.ejecutor = ejecutor;
        this.transferencias = transferencias;
        this.claves = claves;
        this.usuarios = usuarios;
        this.auditoria = auditoria;
    }

    /** Hace la transferencia una sola vez por usuario y clave. Si se repite, devuelve la original. */
    public TransferenciaRespuesta transferir(String nombreUsuario, UUID clave, SolicitudTransferencia solicitud) {
        Usuario usuario = buscarUsuario(nombreUsuario);
        try {
            return transferirUnaVez(usuario, clave, solicitud);
        } catch (TransferenciaRechazadaException ex) {
            auditoria.transferenciaRechazada(usuario, ex.getMotivo());
            throw ex;
        }
    }

    /** Solo la ven el titular de la cuenta de origen y el de la de destino. */
    public TransferenciaRespuesta consultar(String nombreUsuario, UUID identificador) {
        Usuario usuario = buscarUsuario(nombreUsuario);
        return transferencias.findByIdentificador(identificador)
                .filter(transferencia -> transferencia.puedeVerla(usuario))
                .map(TransferenciaRespuesta::de)
                .orElseThrow(() -> new RecursoNoEncontradoException("La transferencia no existe"));
    }

    private TransferenciaRespuesta transferirUnaVez(Usuario usuario, UUID clave, SolicitudTransferencia solicitud) {
        if (solicitud.origen().equals(solicitud.destino())) {
            throw new TransferenciaRechazadaException(MotivoRechazo.CUENTAS_IGUALES);
        }
        byte[] huella = HuellaDePeticion.de(solicitud);
        Optional<TransferenciaRespuesta> anterior = buscarAnterior(usuario, clave, huella);
        if (anterior.isPresent()) {
            return anterior.get();
        }
        try {
            return ejecutor.ejecutar(usuario, clave, huella, solicitud);
        } catch (ClaveRepetidaException ex) {
            // Otra petición igual ha terminado entre la búsqueda y el guardado.
            return buscarAnterior(usuario, clave, huella).orElseThrow(() -> ex);
        }
    }

    private Optional<TransferenciaRespuesta> buscarAnterior(Usuario usuario, UUID clave, byte[] huella) {
        Optional<ClaveIdempotencia> guardada = claves.findByUsuarioAndClave(usuario, clave);
        if (guardada.isPresent() && !MessageDigest.isEqual(guardada.get().getHuella(), huella)) {
            throw new TransferenciaRechazadaException(MotivoRechazo.CLAVE_REUTILIZADA);
        }
        return guardada.map(ClaveIdempotencia::getTransferencia).map(TransferenciaRespuesta::de);
    }

    private Usuario buscarUsuario(String nombre) {
        return usuarios.findByNombre(nombre)
                .orElseThrow(() -> new IllegalStateException("El token es de un usuario que ya no existe"));
    }
}
