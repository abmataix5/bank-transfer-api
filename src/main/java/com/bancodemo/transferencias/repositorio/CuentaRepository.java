package com.bancodemo.transferencias.repositorio;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.QueryHints;

import com.bancodemo.transferencias.dominio.Cuenta;
import com.bancodemo.transferencias.dominio.TipoCuenta;

import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;

public interface CuentaRepository extends JpaRepository<Cuenta, Long> {

    List<Cuenta> findByUsuarioNombreOrderByNumero(String usuario);

    Optional<Cuenta> findByNumeroAndUsuarioNombre(String numero, String usuario);

    /**
     * Bloquea la cuenta (SELECT ... FOR UPDATE) hasta que termina la transacción.
     * Espera 3 segundos como máximo, para que una cuenta ocupada no agote las conexiones.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "3000"))
    Optional<Cuenta> findConBloqueoByNumeroAndTipo(String numero, TipoCuenta tipo);
}
