package com.bancodemo.transferencias.dto;

import com.bancodemo.transferencias.dominio.Cuenta;
import com.bancodemo.transferencias.dominio.EstadoCuenta;

public record CuentaRespuesta(String numero, String titular, EstadoCuenta estado, String saldo) {

    public static CuentaRespuesta de(Cuenta cuenta) {
        return new CuentaRespuesta(
                cuenta.getNumero(),
                cuenta.getTitular(),
                cuenta.getEstado(),
                Importes.aTexto(cuenta.getSaldo()));
    }
}
