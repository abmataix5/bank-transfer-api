package com.bancodemo.transferencias.api;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.bancodemo.transferencias.dto.SolicitudInicioSesion;
import com.bancodemo.transferencias.dto.TokenRespuesta;
import com.bancodemo.transferencias.servicio.InicioSesionService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "Inicio de sesión")
@RestController
public class InicioSesionController {

    private final InicioSesionService sesiones;

    public InicioSesionController(InicioSesionService sesiones) {
        this.sesiones = sesiones;
    }

    @Operation(summary = "Obtener un token de acceso")
    @ApiResponse(responseCode = "200", description = "Token válido 15 minutos")
    @ApiResponse(responseCode = "401", content = @Content,
            description = "Usuario o contraseña incorrectos, o acceso bloqueado temporalmente")
    @SecurityRequirements
    @PostMapping("/auth/login")
    public TokenRespuesta iniciar(@Valid @RequestBody SolicitudInicioSesion solicitud) {
        return sesiones.iniciar(solicitud);
    }
}
