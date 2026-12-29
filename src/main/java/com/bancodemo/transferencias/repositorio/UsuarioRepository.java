package com.bancodemo.transferencias.repositorio;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.bancodemo.transferencias.dominio.Usuario;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByNombre(String nombre);
}
