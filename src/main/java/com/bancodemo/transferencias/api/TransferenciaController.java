package com.bancodemo.transferencias.api;

import java.net.URI;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bancodemo.transferencias.dto.SolicitudTransferencia;
import com.bancodemo.transferencias.dto.TransferenciaRespuesta;
import com.bancodemo.transferencias.servicio.TransferenciaService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/transferencias")
public class TransferenciaController {

    private final TransferenciaService transferencias;

    public TransferenciaController(TransferenciaService transferencias) {
        this.transferencias = transferencias;
    }

    @PostMapping
    public ResponseEntity<TransferenciaRespuesta> transferir(
            @RequestHeader("Idempotency-Key") UUID clave, @Valid @RequestBody SolicitudTransferencia solicitud) {
        TransferenciaRespuesta transferencia = transferencias.transferir(clave, solicitud);
        return ResponseEntity.created(URI.create("/transferencias/" + transferencia.id())).body(transferencia);
    }

    @GetMapping("/{id}")
    public TransferenciaRespuesta consultar(@PathVariable UUID id) {
        return transferencias.consultar(id);
    }
}
