package com.bancodemo.transferencias.api;

import java.net.URI;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "Transferencias")
@RestController
@RequestMapping("/transferencias")
public class TransferenciaController {

    private final TransferenciaService transferencias;

    public TransferenciaController(TransferenciaService transferencias) {
        this.transferencias = transferencias;
    }

    @Operation(summary = "Hacer una transferencia",
            description = "Repetir la petición con la misma clave devuelve la transferencia original sin mover más dinero")
    @ApiResponse(responseCode = "201", description = "Transferencia hecha, o la original si la petición es repetida")
    @ApiResponse(responseCode = "400", content = @Content,
            description = "Falta la clave, hay datos no válidos o las dos cuentas son la misma")
    @ApiResponse(responseCode = "401", content = @Content, description = "Falta el token, no es válido o ha caducado")
    @ApiResponse(responseCode = "403", content = @Content, description = "El usuario no es un cliente")
    @ApiResponse(responseCode = "404", content = @Content,
            description = "La cuenta de origen no existe o es de otra persona")
    @ApiResponse(responseCode = "422", content = @Content, description = """
            Saldo insuficiente, cuenta de origen bloqueada, destino no disponible o clave ya usada con otros datos""")
    @ApiResponse(responseCode = "503", content = @Content,
            description = "Servicio ocupado: se puede repetir con la misma clave")
    @PostMapping
    public ResponseEntity<TransferenciaRespuesta> transferir(
            @AuthenticationPrincipal(expression = "subject") String usuario,
            @Parameter(description = "UUID que genera el cliente para cada transferencia nueva")
            @RequestHeader("Idempotency-Key") UUID clave,
            @Valid @RequestBody SolicitudTransferencia solicitud) {
        TransferenciaRespuesta transferencia = transferencias.transferir(usuario, clave, solicitud);
        return ResponseEntity.created(URI.create("/transferencias/" + transferencia.id())).body(transferencia);
    }

    @Operation(summary = "Ver una transferencia que he enviado o recibido")
    @ApiResponse(responseCode = "200", description = "La transferencia")
    @ApiResponse(responseCode = "404", content = @Content,
            description = "La transferencia no existe o es entre otras personas")
    @GetMapping("/{id}")
    public TransferenciaRespuesta consultar(
            @AuthenticationPrincipal(expression = "subject") String usuario, @PathVariable UUID id) {
        return transferencias.consultar(usuario, id);
    }
}
