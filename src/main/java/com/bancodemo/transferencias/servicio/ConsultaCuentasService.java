package com.bancodemo.transferencias.servicio;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bancodemo.transferencias.dominio.Cuenta;
import com.bancodemo.transferencias.dto.CuentaRespuesta;
import com.bancodemo.transferencias.dto.MovimientoRespuesta;
import com.bancodemo.transferencias.dto.PaginaRespuesta;
import com.bancodemo.transferencias.repositorio.ApunteRepository;
import com.bancodemo.transferencias.repositorio.CuentaRepository;

/** Cada cliente consulta solo sus cuentas. Una ajena responde igual que una que no existe. */
@Service
@Transactional(readOnly = true)
public class ConsultaCuentasService {

    private final CuentaRepository cuentas;
    private final ApunteRepository apuntes;

    public ConsultaCuentasService(CuentaRepository cuentas, ApunteRepository apuntes) {
        this.cuentas = cuentas;
        this.apuntes = apuntes;
    }

    public List<CuentaRespuesta> listarCuentas(String usuario) {
        return cuentas.findByUsuarioNombreOrderByNumero(usuario).stream()
                .map(CuentaRespuesta::de)
                .toList();
    }

    public PaginaRespuesta<MovimientoRespuesta> listarMovimientos(
            String usuario, String numero, int pagina, int tamano) {
        Cuenta cuenta = cuentas.findByNumeroAndUsuarioNombre(numero, usuario)
                .orElseThrow(() -> new RecursoNoEncontradoException("La cuenta no existe"));

        return PaginaRespuesta.de(apuntes
                .findByCuentaOrderByIdDesc(cuenta, Paginas.de(pagina, tamano))
                .map(MovimientoRespuesta::de));
    }
}
