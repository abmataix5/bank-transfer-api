package com.bancodemo.transferencias.repositorio;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.bancodemo.transferencias.dominio.Apunte;
import com.bancodemo.transferencias.dominio.Cuenta;

public interface ApunteRepository extends JpaRepository<Apunte, Long> {

    // Trae la transferencia en la misma consulta. Sin esto habría una consulta más por cada apunte.
    @EntityGraph(attributePaths = "transferencia")
    Page<Apunte> findByCuentaOrderByIdDesc(Cuenta cuenta, Pageable pagina);
}
