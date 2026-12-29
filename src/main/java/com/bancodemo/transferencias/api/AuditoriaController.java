package com.bancodemo.transferencias.api;

import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bancodemo.transferencias.dto.AuditoriaRespuesta;
import com.bancodemo.transferencias.dto.PaginaRespuesta;
import com.bancodemo.transferencias.servicio.AuditoriaService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "Auditoría")
@RestController
public class AuditoriaController {

    private final AuditoriaService auditoria;

    public AuditoriaController(AuditoriaService auditoria) {
        this.auditoria = auditoria;
    }

    @Operation(summary = "Ver transferencias hechas, rechazos e inicios de sesión fallidos",
            description = "Solo para el rol AUDITOR")
    @ApiResponse(responseCode = "200", description = "Una página de registros, del más reciente al más antiguo")
    @ApiResponse(responseCode = "403", description = "El usuario no es auditor", content = @Content)
    @Paginado
    @GetMapping("/auditoria")
    public PaginaRespuesta<AuditoriaRespuesta> listar(@Parameter(hidden = true) Pageable pagina) {
        return auditoria.listar(pagina.getPageNumber(), pagina.getPageSize());
    }
}
