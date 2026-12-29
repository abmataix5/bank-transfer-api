package com.bancodemo.transferencias.repositorio;

import java.time.Instant;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.bancodemo.transferencias.dominio.AccionAuditada;
import com.bancodemo.transferencias.dominio.RegistroAuditoria;
import com.bancodemo.transferencias.dominio.Usuario;

public interface RegistroAuditoriaRepository extends JpaRepository<RegistroAuditoria, Long> {

    @EntityGraph(attributePaths = "usuario")
    Page<RegistroAuditoria> findAllByOrderByIdDesc(Pageable pagina);

    long countByUsuarioAndAccionAndMotivoAndFechaAfter(
            Usuario usuario, AccionAuditada accion, String motivo, Instant desde);
}
