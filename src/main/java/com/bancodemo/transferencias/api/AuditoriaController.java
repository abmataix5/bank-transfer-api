package com.bancodemo.transferencias.api;

import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bancodemo.transferencias.dto.AuditoriaRespuesta;
import com.bancodemo.transferencias.dto.PaginaRespuesta;
import com.bancodemo.transferencias.servicio.AuditoriaService;

@RestController
public class AuditoriaController {

    private final AuditoriaService auditoria;

    public AuditoriaController(AuditoriaService auditoria) {
        this.auditoria = auditoria;
    }

    @GetMapping("/auditoria")
    public PaginaRespuesta<AuditoriaRespuesta> listar(Pageable pagina) {
        return auditoria.listar(pagina.getPageNumber(), pagina.getPageSize());
    }
}
