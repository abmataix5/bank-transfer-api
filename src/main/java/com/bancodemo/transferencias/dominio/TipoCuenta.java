package com.bancodemo.transferencias.dominio;

public enum TipoCuenta {
    CLIENTE,
    /** Cuenta del propio banco. Es la única que puede tener saldo negativo. */
    INTERNA
}
