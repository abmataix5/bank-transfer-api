package com.bancodemo.transferencias.servicio;

import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bancodemo.transferencias.dominio.Cuenta;
import com.bancodemo.transferencias.dominio.TipoCuenta;
import com.bancodemo.transferencias.dto.CuentaRespuesta;
import com.bancodemo.transferencias.dto.MovimientoRespuesta;
import com.bancodemo.transferencias.dto.PaginaRespuesta;
import com.bancodemo.transferencias.repositorio.ApunteRepository;
import com.bancodemo.transferencias.repositorio.CuentaRepository;

/** Consultas de cuentas de clientes. La cuenta interna del banco no se muestra. */
@Service
@Transactional(readOnly = true)
public class ConsultaCuentasService {

    private final CuentaRepository cuentas;
    private final ApunteRepository apuntes;

    public ConsultaCuentasService(CuentaRepository cuentas, ApunteRepository apuntes) {
        this.cuentas = cuentas;
        this.apuntes = apuntes;
    }

    public List<CuentaRespuesta> listarCuentas() {
        return cuentas.findByTipoOrderByNumero(TipoCuenta.CLIENTE).stream()
                .map(CuentaRespuesta::de)
                .toList();
    }

    public PaginaRespuesta<MovimientoRespuesta> listarMovimientos(String numero, int pagina, int tamano) {
        Cuenta cuenta = cuentas.findByNumeroAndTipo(numero, TipoCuenta.CLIENTE)
                .orElseThrow(() -> new RecursoNoEncontradoException("La cuenta no existe"));

        // JPA cuenta las filas que se salta con un int. Más allá de ese límite no hay datos: se devuelve una página vacía.
        int paginaPosible = Math.min(pagina, Integer.MAX_VALUE / tamano);

        return PaginaRespuesta.de(apuntes
                .findByCuentaOrderByIdDesc(cuenta, PageRequest.of(paginaPosible, tamano))
                .map(MovimientoRespuesta::de));
    }
}
