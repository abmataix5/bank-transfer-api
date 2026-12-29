package com.bancodemo.transferencias.api;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.bancodemo.transferencias.dto.SolicitudInicioSesion;
import com.bancodemo.transferencias.dto.TokenRespuesta;
import com.bancodemo.transferencias.servicio.InicioSesionService;

import jakarta.validation.Valid;

@RestController
public class InicioSesionController {

    private final InicioSesionService sesiones;

    public InicioSesionController(InicioSesionService sesiones) {
        this.sesiones = sesiones;
    }

    @PostMapping("/auth/login")
    public TokenRespuesta iniciar(@Valid @RequestBody SolicitudInicioSesion solicitud) {
        return sesiones.iniciar(solicitud);
    }
}
