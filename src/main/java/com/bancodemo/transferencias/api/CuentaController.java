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

@RestController
@RequestMapping("/cuentas")
public class CuentaController {

    private final ConsultaCuentasService consultas;

    public CuentaController(ConsultaCuentasService consultas) {
        this.consultas = consultas;
    }

    @GetMapping
    public List<CuentaRespuesta> listar(@AuthenticationPrincipal(expression = "subject") String usuario) {
        return consultas.listarCuentas(usuario);
    }

    // Solo se usan la página y el tamaño: el orden de los movimientos no lo elige el cliente.
    @GetMapping("/{numero}/movimientos")
    public PaginaRespuesta<MovimientoRespuesta> movimientos(
            @AuthenticationPrincipal(expression = "subject") String usuario,
            @PathVariable String numero, Pageable pagina) {
        return consultas.listarMovimientos(usuario, numero, pagina.getPageNumber(), pagina.getPageSize());
    }
}
