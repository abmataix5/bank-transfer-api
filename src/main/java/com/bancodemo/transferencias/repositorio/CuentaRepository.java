package com.bancodemo.transferencias.repositorio;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.bancodemo.transferencias.dominio.Cuenta;
import com.bancodemo.transferencias.dominio.TipoCuenta;

public interface CuentaRepository extends JpaRepository<Cuenta, Long> {

    List<Cuenta> findByTipoOrderByNumero(TipoCuenta tipo);

    Optional<Cuenta> findByNumeroAndTipo(String numero, TipoCuenta tipo);
}
