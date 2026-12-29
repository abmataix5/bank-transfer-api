package com.bancodemo.transferencias.repositorio;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.bancodemo.transferencias.dominio.Transferencia;

public interface TransferenciaRepository extends JpaRepository<Transferencia, Long> {

    @EntityGraph(attributePaths = {"origen", "destino"})
    Optional<Transferencia> findByIdentificador(UUID identificador);
}
