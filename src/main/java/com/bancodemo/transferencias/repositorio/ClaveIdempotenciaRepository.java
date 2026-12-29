package com.bancodemo.transferencias.repositorio;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.bancodemo.transferencias.dominio.ClaveIdempotencia;
import com.bancodemo.transferencias.dominio.Usuario;

public interface ClaveIdempotenciaRepository extends JpaRepository<ClaveIdempotencia, Long> {

    @EntityGraph(attributePaths = {"transferencia.origen", "transferencia.destino"})
    Optional<ClaveIdempotencia> findByUsuarioAndClave(Usuario usuario, UUID clave);
}
