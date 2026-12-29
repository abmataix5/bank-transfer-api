package com.bancodemo.transferencias;

import org.springframework.boot.test.context.TestComponent;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.bancodemo.transferencias.repositorio.UsuarioRepository;
import com.bancodemo.transferencias.seguridad.EmisorDeTokens;

/** Añade a las peticiones un token real, sin pasar por el inicio de sesión. */
@TestComponent
class Sesiones {

    private final UsuarioRepository usuarios;
    private final EmisorDeTokens emisor;

    Sesiones(UsuarioRepository usuarios, EmisorDeTokens emisor) {
        this.usuarios = usuarios;
        this.emisor = emisor;
    }

    RequestPostProcessor de(String usuario) {
        return conToken(token(usuario));
    }

    String token(String usuario) {
        return emisor.emitir(usuarios.findByNombre(usuario).orElseThrow()).token();
    }

    static RequestPostProcessor conToken(String token) {
        return peticion -> {
            peticion.addHeader(HttpHeaders.AUTHORIZATION, "Bearer " + token);
            return peticion;
        };
    }
}
