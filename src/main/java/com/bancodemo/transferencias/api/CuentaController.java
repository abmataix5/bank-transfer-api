package com.bancodemo.transferencias.api;

import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bancodemo.transferencias.dto.CuentaRespuesta;
import com.bancodemo.transferencias.dto.MovimientoRespuesta;
import com.bancodemo.transferencias.dto.PaginaRespuesta;
import com.bancodemo.transferencias.servicio.ConsultaCuentasService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "Cuentas")
@RestController
@RequestMapping("/cuentas")
public class CuentaController {

    private final ConsultaCuentasService consultas;

    public CuentaController(ConsultaCuentasService consultas) {
        this.consultas = consultas;
    }

    @Operation(summary = "Ver mis cuentas")
    @GetMapping
    public List<CuentaRespuesta> listar(@AuthenticationPrincipal(expression = "subject") String usuario) {
        return consultas.listarCuentas(usuario);
    }

    // Solo se usan la página y el tamaño: el orden de los movimientos no lo elige el cliente.
    @Operation(summary = "Ver los movimientos de una cuenta mía, del más reciente al más antiguo")
    @ApiResponse(responseCode = "200", description = "Una página de movimientos")
    @ApiResponse(responseCode = "404", description = "La cuenta no existe o es de otra persona", content = @Content)
    @Paginado
    @GetMapping("/{numero}/movimientos")
    public PaginaRespuesta<MovimientoRespuesta> movimientos(
            @AuthenticationPrincipal(expression = "subject") String usuario,
            @PathVariable String numero, @Parameter(hidden = true) Pageable pagina) {
        return consultas.listarMovimientos(usuario, numero, pagina.getPageNumber(), pagina.getPageSize());
    }
}
