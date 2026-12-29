package com.bancodemo.transferencias.servicio;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bancodemo.transferencias.dominio.AccionAuditada;
import com.bancodemo.transferencias.dominio.RegistroAuditoria;
import com.bancodemo.transferencias.dominio.Usuario;
import com.bancodemo.transferencias.dto.AuditoriaRespuesta;
import com.bancodemo.transferencias.dto.PaginaRespuesta;
import com.bancodemo.transferencias.repositorio.RegistroAuditoriaRepository;
import com.bancodemo.transferencias.seguridad.IdentificadorDePeticion;

@Service
public class AuditoriaService {

    private final RegistroAuditoriaRepository registros;

    public AuditoriaService(RegistroAuditoriaRepository registros) {
        this.registros = registros;
    }

    /** Se une a la transacción de la transferencia: no puede haber una hecha y sin anotar. */
    @Transactional
    public void transferenciaHecha(Usuario usuario, UUID transferencia) {
        registros.save(RegistroAuditoria.transferenciaHecha(
                usuario, transferencia, IdentificadorDePeticion.actual()));
    }

    /** Hay que llamarlo cuando la transacción de la transferencia ya se ha deshecho, para no desaparecer con ella. */
    @Transactional
    public void transferenciaRechazada(Usuario usuario, MotivoRechazo motivo) {
        registros.save(RegistroAuditoria.rechazo(
                usuario, AccionAuditada.TRANSFERENCIA, motivo.name(), IdentificadorDePeticion.actual()));
    }

    @Transactional
    public void inicioDeSesionFallido(Usuario usuario, MotivoAccesoDenegado motivo) {
        registros.save(RegistroAuditoria.rechazo(
                usuario, AccionAuditada.INICIO_SESION, motivo.name(), IdentificadorDePeticion.actual()));
    }

    @Transactional(readOnly = true)
    public long clavesIncorrectas(Usuario usuario, Duration periodo) {
        return registros.countByUsuarioAndAccionAndMotivoAndFechaAfter(usuario, AccionAuditada.INICIO_SESION,
                MotivoAccesoDenegado.CLAVE_INCORRECTA.name(), Instant.now().minus(periodo));
    }

    @Transactional(readOnly = true)
    public PaginaRespuesta<AuditoriaRespuesta> listar(int pagina, int tamano) {
        return PaginaRespuesta.de(registros.findAllByOrderByIdDesc(Paginas.de(pagina, tamano))
                .map(AuditoriaRespuesta::de));
    }
}
