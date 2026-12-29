package com.bancodemo.transferencias.servicio;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.bancodemo.transferencias.dominio.Usuario;
import com.bancodemo.transferencias.dto.SolicitudInicioSesion;
import com.bancodemo.transferencias.dto.TokenRespuesta;
import com.bancodemo.transferencias.repositorio.UsuarioRepository;
import com.bancodemo.transferencias.seguridad.EmisorDeTokens;

@Service
public class InicioSesionService {

    private static final int INTENTOS_PERMITIDOS = 5;
    private static final Duration PERIODO = Duration.ofMinutes(15);

    private final UsuarioRepository usuarios;
    private final PasswordEncoder codificador;
    private final EmisorDeTokens emisor;
    private final AuditoriaService auditoria;
    private final String hashSinUsuario;

    public InicioSesionService(UsuarioRepository usuarios, PasswordEncoder codificador, EmisorDeTokens emisor,
            AuditoriaService auditoria) {
        this.usuarios = usuarios;
        this.codificador = codificador;
        this.emisor = emisor;
        this.auditoria = auditoria;
        this.hashSinUsuario = codificador.encode(UUID.randomUUID().toString());
    }

    /** Sin transacción propia: comprobar la contraseña es lento a propósito y no debe ocupar una conexión. */
    public TokenRespuesta iniciar(SolicitudInicioSesion solicitud) {
        Optional<Usuario> encontrado = usuarios.findByNombre(solicitud.usuario());
        // Se compara aunque el usuario no exista. Si no, la respuesta más rápida revelaría que no existe.
        boolean claveCorrecta = codificador.matches(
                solicitud.clave(), encontrado.map(Usuario::getClaveHash).orElse(hashSinUsuario));

        if (encontrado.isEmpty()) {
            throw denegar(null, MotivoAccesoDenegado.USUARIO_DESCONOCIDO);
        }
        Usuario usuario = encontrado.get();
        if (auditoria.clavesIncorrectas(usuario, PERIODO) >= INTENTOS_PERMITIDOS) {
            throw denegar(usuario, MotivoAccesoDenegado.ACCESO_BLOQUEADO);
        }
        if (!claveCorrecta) {
            throw denegar(usuario, MotivoAccesoDenegado.CLAVE_INCORRECTA);
        }
        return emisor.emitir(usuario);
    }

    private AccesoDenegadoException denegar(Usuario usuario, MotivoAccesoDenegado motivo) {
        auditoria.inicioDeSesionFallido(usuario, motivo);
        return new AccesoDenegadoException();
    }
}
