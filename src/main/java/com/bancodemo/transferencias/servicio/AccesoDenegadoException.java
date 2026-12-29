package com.bancodemo.transferencias.servicio;

/** Mismo mensaje en todos los casos, para no revelar qué usuarios existen ni cuáles están bloqueados. */
public class AccesoDenegadoException extends RuntimeException {

    public AccesoDenegadoException() {
        super("Usuario o contraseña incorrectos, o acceso bloqueado temporalmente");
    }
}
